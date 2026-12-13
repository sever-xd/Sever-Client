use std::sync::{Arc, Mutex};

use grammers_client::{Client, SignInError};
use grammers_mtsender::SenderPool;
use grammers_session::storages::SqliteSession;
use tokio::runtime::{Builder, Runtime};

mod folders;
use folders::ChatFolder;
use grammers_client::{media::ChatPhoto, tl};
uniffi::setup_scaffolding!();

#[derive(Debug, thiserror::Error, uniffi::Error)]
pub enum SeverError {
    #[error("Invalid client configuration")]
    InvalidConfiguration,
    #[error("Invalid phone number")]
    InvalidPhone,
    #[error("A login code has not been requested")]
    LoginCodeNotRequested,
    #[error("The login code is invalid")]
    InvalidCode,
    #[error("The 2FA password is invalid")]
    InvalidPassword,
    #[error("A 2FA password is required")]
    PasswordRequired,
    #[error("Registration must be completed in an official Telegram app")]
    OfficialAppRegistrationRequired,
    #[error("Telegram request failed: {0}")]
    Telegram(String),
}

enum LoginState {
    Code(grammers_client::client::LoginToken),
    Password(grammers_client::client::PasswordToken),
}

use grammers_client::{client::DialogIter, message::Message, peer::Peer};
use grammers_session::types::PeerRef;
use std::collections::HashMap;

#[derive(uniffi::Record)]
pub struct Conversation {
    pub id: i64,
    pub title: String,
    pub kind: String,
    pub preview: String,
    pub username: String,
    pub photo_id: i64,
    pub unread: i32,
    pub pinned: bool,
    pub archived: bool,
    pub folders: Vec<i32>,
    pub timestamp: i64,
}
#[derive(uniffi::Record)]
pub struct ChatEntry {
    pub id: i32,
    pub author: String,
    pub body: String,
    pub sent_at: i64,
    pub outgoing: bool,
    pub edited: bool,
}

fn body(m: &Message) -> String {
    if m.text().is_empty() {
        if m.media().is_some() {
            "Вложение".into()
        } else {
            "Событие чата".into()
        }
    } else {
        m.text().into()
    }
}

impl From<Message> for ChatEntry {
    fn from(m: Message) -> Self {
        Self {
            id: m.id(),
            author: m.sender().and_then(Peer::name).unwrap_or_default().into(),
            body: body(&m),
            sent_at: m.date().timestamp(),
            outgoing: m.outgoing(),
            edited: m.edit_date().is_some(),
        }
    }
}

fn valid_text(text: &str) -> bool {
    !text.trim().is_empty() && text.chars().count() <= 4096
}

struct CoreState {
    peers: HashMap<i64, PeerRef>,
    photos: HashMap<i64, i64>,
    filters: Vec<folders::Rule>,
    dialogs: Option<DialogIter>,
    client: Client,
    login: Option<LoginState>,
}

/// Local MTProto client. It contains credentials only in memory and stores the
/// Grammers session in the app-private path supplied by Android.
#[derive(uniffi::Object)]
pub struct SeverCore {
    runtime: Runtime,
    state: Mutex<CoreState>,
    api_hash: String,
}

#[uniffi::export]
impl SeverCore {
    #[uniffi::constructor]
    pub fn new(
        api_id: i32,
        api_hash: String,
        session_path: String,
    ) -> Result<Arc<Self>, SeverError> {
        if api_id <= 0 || api_hash.trim().is_empty() || session_path.trim().is_empty() {
            return Err(SeverError::InvalidConfiguration);
        }

        let runtime = Builder::new_multi_thread()
            .worker_threads(2)
            .enable_all()
            .build()
            .map_err(|error| SeverError::Telegram(error.to_string()))?;
        let session = runtime
            .block_on(SqliteSession::open(&session_path))
            .map_err(|error| SeverError::Telegram(error.to_string()))?;
        let session = Arc::new(session);
        let SenderPool { runner, handle, .. } = SenderPool::new(Arc::clone(&session), api_id);
        let client = Client::new(handle);
        runtime.spawn(runner.run());

        Ok(Arc::new(Self {
            runtime,
            state: Mutex::new(CoreState {
                client,
                login: None,
                peers: HashMap::new(),
                photos: HashMap::new(),
                filters: Vec::new(),
                dialogs: None,
            }),
            api_hash,
        }))
    }

    /// Ask Telegram to send an authorization code. The returned state is UI
    /// guidance only; Telegram remains the source of authorization truth.
    pub fn request_login_code(&self, phone: String) -> Result<String, SeverError> {
        let phone = normalize_phone(&phone).ok_or(SeverError::InvalidPhone)?;
        let mut state = self.lock_state()?;
        let token = self
            .runtime
            .block_on(state.client.request_login_code(&phone, &self.api_hash))
            .map_err(|error| SeverError::Telegram(error.to_string()))?;
        state.login = Some(LoginState::Code(token));
        Ok("CODE_SENT".to_owned())
    }

    /// Submit the code received from Telegram. Returns `PASSWORD_REQUIRED`
    /// when the account has Telegram two-step verification enabled.
    pub fn submit_login_code(&self, code: String) -> Result<String, SeverError> {
        let code = code.trim();
        if code.is_empty() {
            return Err(SeverError::InvalidCode);
        }

        let mut state = self.lock_state()?;
        let token = match state.login.take() {
            Some(LoginState::Code(token)) => token,
            other => {
                state.login = other;
                return Err(SeverError::LoginCodeNotRequested);
            }
        };

        match self.runtime.block_on(state.client.sign_in(&token, code)) {
            Ok(_) => Ok("AUTHORIZED".to_owned()),
            Err(SignInError::PasswordRequired(token)) => {
                state.login = Some(LoginState::Password(token));
                Ok("PASSWORD_REQUIRED".to_owned())
            }
            Err(SignInError::InvalidCode) => {
                state.login = Some(LoginState::Code(token));
                Err(SeverError::InvalidCode)
            }
            Err(SignInError::SignUpRequired) => Err(SeverError::OfficialAppRegistrationRequired),
            Err(error) => Err(SeverError::Telegram(error.to_string())),
        }
    }

    /// Submit the Telegram 2FA password. It is passed directly to Grammers and
    /// is never returned, persisted by Sever, or sent to Sever's service.
    pub fn submit_password(&self, password: String) -> Result<String, SeverError> {
        if password.is_empty() {
            return Err(SeverError::InvalidPassword);
        }

        let mut state = self.lock_state()?;
        let token = match state.login.take() {
            Some(LoginState::Password(token)) => token,
            other => {
                state.login = other;
                return Err(SeverError::PasswordRequired);
            }
        };

        match self
            .runtime
            .block_on(state.client.check_password(token, password.as_bytes()))
        {
            Ok(_) => Ok("AUTHORIZED".to_owned()),
            Err(SignInError::InvalidPassword(token)) => {
                state.login = Some(LoginState::Password(token));
                Err(SeverError::InvalidPassword)
            }
            Err(error) => Err(SeverError::Telegram(error.to_string())),
        }
    }

    pub fn chat_folders(&self) -> Result<Vec<ChatFolder>, SeverError> {
        let client = self.lock_state()?.client.clone();
        let tl::enums::messages::DialogFilters::Filters(filters) = self
            .runtime
            .block_on(client.invoke(&tl::functions::messages::GetDialogFilters {}))
            .map_err(|e| SeverError::Telegram(e.to_string()))?;
        let me = if filters.filters.len() > 1 {
            self.runtime
                .block_on(client.get_me())
                .map_err(|e| SeverError::Telegram(e.to_string()))?
                .id()
                .bot_api_dialog_id()
        } else {
            0
        };
        let rules: Vec<_> = filters
            .filters
            .into_iter()
            .filter_map(|f| folders::Rule::parse(f, me))
            .collect();
        let out = rules.iter().map(|f| f.folder.clone()).collect();
        self.lock_state()?.filters = rules;
        Ok(out)
    }

    pub fn avatar(&self, chat: i64) -> Result<Vec<u8>, SeverError> {
        let (client, peer) = self.resolve(chat)?;
        let Some(photo_id) = self.lock_state()?.photos.get(&chat).copied() else {
            return Ok(vec![]);
        };
        let photo = ChatPhoto {
            raw: tl::enums::InputFileLocation::InputPeerPhotoFileLocation(
                tl::types::InputPeerPhotoFileLocation {
                    peer: peer.into(),
                    photo_id,
                    big: false,
                },
            ),
        };
        self.runtime.block_on(async {
            let mut download = client.iter_download(&photo).chunk_size(65536);
            let mut bytes = Vec::new();
            while let Some(chunk) = download
                .next()
                .await
                .map_err(|e| SeverError::Telegram(e.to_string()))?
            {
                if bytes.len() + chunk.len() > 524288 {
                    return Ok(vec![]);
                }
                bytes.extend(chunk);
            }
            Ok(bytes)
        })
    }

    pub fn conversations(&self, reset: bool) -> Result<Vec<Conversation>, SeverError> {
        let mut state = self.lock_state()?;
        if reset || state.dialogs.is_none() {
            state.dialogs = Some(state.client.iter_dialogs());
            state.peers.clear();
            state.photos.clear();
        }
        let mut result = Vec::new();
        for _ in 0..40 {
            let iter = state
                .dialogs
                .as_mut()
                .ok_or(SeverError::InvalidConfiguration)?;
            let Some(d) = self
                .runtime
                .block_on(iter.next())
                .map_err(|e| SeverError::Telegram(e.to_string()))?
            else {
                break;
            };
            let id = d.peer_id().bot_api_dialog_id();
            state.peers.insert(id, d.peer_ref());
            let photo_id = match d.peer() {
                Peer::User(u) => u.photo().map(|p| p.photo_id),
                Peer::Group(g) => g.photo().map(|p| p.photo_id),
                Peer::Channel(c) => c.photo().map(|p| p.photo_id),
            };
            if let Some(photo) = photo_id {
                state.photos.insert(id, photo);
            }
            let tl::enums::Dialog::Dialog(raw) = &d.raw else {
                continue;
            };
            let tl::enums::PeerNotifySettings::Settings(settings) = &raw.notify_settings;
            let now = std::time::SystemTime::now()
                .duration_since(std::time::UNIX_EPOCH)
                .unwrap_or_default()
                .as_secs() as i64;
            let archived = raw.folder_id == Some(1);
            let flags = [
                archived,
                settings.mute_until.is_some_and(|t| i64::from(t) > now)
                    && raw.unread_mentions_count == 0,
                raw.unread_count == 0 && !raw.unread_mark,
            ];
            let folders = state
                .filters
                .iter()
                .filter(|r| r.contains(id, folders::category(d.peer()), flags))
                .map(|r| r.folder.id)
                .collect();
            let kind = match d.peer() {
                Peer::User(u) if u.is_bot() => "Бот",
                Peer::User(_) => "Личный",
                Peer::Group(_) => "Группа",
                Peer::Channel(_) => "Канал",
            };
            result.push(Conversation {
                id,
                username: d.peer().username().unwrap_or_default().into(),
                photo_id: photo_id.unwrap_or_default(),
                unread: raw.unread_count,
                pinned: raw.pinned,
                archived,
                folders,
                timestamp: d.last_message.as_ref().map_or(0, |m| m.date().timestamp()),
                title: d.peer().name().unwrap_or("Без имени").into(),
                kind: kind.into(),
                preview: d
                    .last_message
                    .as_ref()
                    .map(|m| body(m).chars().take(100).collect())
                    .unwrap_or_default(),
            });
        }
        Ok(result)
    }

    pub fn history(&self, chat: i64, before: i32) -> Result<Vec<ChatEntry>, SeverError> {
        let (client, peer) = self.resolve(chat)?;
        let mut iter = client.iter_messages(peer).offset_id(before).limit(40);
        self.runtime.block_on(async {
            let mut rows = Vec::new();
            while let Some(m) = iter
                .next()
                .await
                .map_err(|e| SeverError::Telegram(e.to_string()))?
            {
                rows.push(m.into());
            }
            Ok(rows)
        })
    }

    pub fn send_text(&self, chat: i64, text: String) -> Result<ChatEntry, SeverError> {
        if !valid_text(&text) {
            return Err(SeverError::InvalidConfiguration);
        }
        let (client, peer) = self.resolve(chat)?;
        self.runtime
            .block_on(client.send_message(peer, text))
            .map(Into::into)
            .map_err(|e| SeverError::Telegram(e.to_string()))
    }

    pub fn react(&self, chat: i64, message: i32, emoji: String) -> Result<(), SeverError> {
        let (client, peer) = self.resolve(chat)?;
        self.runtime
            .block_on(client.send_reactions(
                peer,
                message,
                if emoji.is_empty() {
                    grammers_client::message::InputReactions::remove()
                } else {
                    emoji.into()
                },
            ))
            .map_err(|e| SeverError::Telegram(e.to_string()))
    }

    pub fn is_authorized(&self) -> Result<bool, SeverError> {
        let state = self.lock_state()?;
        self.runtime
            .block_on(state.client.is_authorized())
            .map_err(|error| SeverError::Telegram(error.to_string()))
    }
}

impl SeverCore {
    fn resolve(&self, id: i64) -> Result<(Client, PeerRef), SeverError> {
        let state = self.lock_state()?;
        Ok((
            state.client.clone(),
            *state
                .peers
                .get(&id)
                .ok_or(SeverError::InvalidConfiguration)?,
        ))
    }

    fn lock_state(&self) -> Result<std::sync::MutexGuard<'_, CoreState>, SeverError> {
        self.state
            .lock()
            .map_err(|_| SeverError::Telegram("client state unavailable".into()))
    }
}

fn normalize_phone(phone: &str) -> Option<String> {
    let phone = phone.trim();
    let digits = phone.strip_prefix('+')?;
    (digits.len() >= 7 && digits.len() <= 15 && digits.bytes().all(|c| c.is_ascii_digit()))
        .then(|| phone.to_owned())
}

#[cfg(test)]
mod tests {
    use super::{normalize_phone, valid_text};
    #[test]
    fn text_limits() {
        assert!(!valid_text("  "));
        assert!(valid_text(&"я".repeat(4096)));
        assert!(!valid_text(&"я".repeat(4097)));
    }

    #[test]
    fn accepts_international_e164_phone() {
        assert_eq!(
            normalize_phone(" +14155552671 ").as_deref(),
            Some("+14155552671")
        );
    }

    #[test]
    fn rejects_phone_without_plus_or_with_non_digits() {
        assert!(normalize_phone("14155552671").is_none());
        assert!(normalize_phone("+1-415-555-2671").is_none());
    }
}
