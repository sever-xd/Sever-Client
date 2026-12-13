use grammers_client::{peer::Peer, tl};
use grammers_session::types::PeerRef;
use tl::enums::{DialogFilter, InputPeer};

#[derive(Clone, uniffi::Record)]
pub struct ChatFolder {
    pub id: i32,
    pub title: String,
    pub pinned: Vec<i64>,
}
pub struct Rule {
    pub folder: ChatFolder,
    pub pins: Vec<i64>,
    include: Vec<i64>,
    exclude: Vec<i64>,
    categories: [bool; 5],
    skip: [bool; 3],
}
fn ids(peers: Vec<InputPeer>, me: i64) -> Vec<i64> {
    peers
        .iter()
        .filter_map(|p| match p {
            InputPeer::Empty => None,
            InputPeer::PeerSelf => Some(me),
            _ => Some(PeerRef::from(p).id.bot_api_dialog_id()),
        })
        .collect()
}
pub fn category(peer: &Peer) -> usize {
    match peer {
        Peer::User(u) if u.is_bot() => 0,
        Peer::User(u) if u.contact() => 1,
        Peer::User(_) => 2,
        Peer::Group(_) => 3,
        Peer::Channel(_) => 4,
    }
}
impl Rule {
    pub fn parse(raw: DialogFilter, me: i64) -> Option<Self> {
        let (id, title, pins, include, exclude, categories, skip) = match raw {
            DialogFilter::Filter(f) => (
                f.id,
                f.title,
                f.pinned_peers,
                f.include_peers,
                f.exclude_peers,
                [f.bots, f.contacts, f.non_contacts, f.groups, f.broadcasts],
                [f.exclude_archived, f.exclude_muted, f.exclude_read],
            ),
            DialogFilter::Chatlist(f) => (
                f.id,
                f.title,
                f.pinned_peers,
                f.include_peers,
                vec![],
                [false; 5],
                [false; 3],
            ),
            _ => return None,
        };
        let tl::enums::TextWithEntities::Entities(t) = title;
        Some(Self {
            folder: ChatFolder {
                id,
                title: t.text,
                pinned: ids(pins.clone(), me),
            },
            pins: ids(pins, me),
            include: ids(include, me),
            exclude: ids(exclude, me),
            categories,
            skip,
        })
    }
    pub fn contains(&self, id: i64, category: usize, flags: [bool; 3]) -> bool {
        !self.exclude.contains(&id)
            && (self.pins.contains(&id)
                || self.include.contains(&id)
                || (self.categories[category]
                    && !self.skip.iter().zip(flags).any(|(s, f)| *s && f)))
    }
}
#[test]
fn explicit_rules_override_categories() {
    let rule = Rule {
        folder: ChatFolder {
            id: 2,
            pinned: vec![1],
            title: "Work".into(),
        },
        pins: vec![1],
        include: vec![2],
        exclude: vec![3],
        categories: [false, false, false, true, false],
        skip: [true, false, true],
    };
    assert!(rule.contains(1, 0, [true; 3]));
    assert!(rule.contains(2, 4, [true; 3]));
    assert!(!rule.contains(3, 3, [false; 3]));
    assert!(rule.contains(4, 3, [false, true, false]));
    assert!(!rule.contains(4, 3, [false, false, true]));
    assert!(!rule.contains(4, 3, [true, false, false]));
    assert!(!rule.contains(4, 0, [false; 3]));
}
