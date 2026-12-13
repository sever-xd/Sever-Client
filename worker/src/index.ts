interface Env {
  SUPABASE_URL: string;
  SUPABASE_ANON_KEY: string;
}

interface SupabaseUser {
  id: string;
}

interface AppearanceInput {
  avatarFrame?: string | null;
  banner?: string | null;
  nicknameStyle?: {
    colors: string[];
    effect: "solid" | "gradient" | "rainbow" | "neon" | "fire" | "ice" | "lightning" | "chrome" | "glitch";
    speed: number;
    intensity: number;
  };
  hideBadge?: boolean;
}

const json = (body: unknown, status = 200): Response =>
  Response.json(body, { status, headers: { "cache-control": "no-store" } });

function validId(value: string): boolean {
  return /^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i.test(value);
}

async function authenticatedUser(request: Request, env: Env): Promise<SupabaseUser | null> {
  const token = request.headers.get("authorization")?.replace(/^Bearer\s+/i, "");
  if (!token || token.length > 8192) return null;
  try {
    const response = await fetch(`${env.SUPABASE_URL.replace(/\/$/, "")}/auth/v1/user`, {
      headers: { apikey: env.SUPABASE_ANON_KEY, authorization: `Bearer ${token}` },
    });
    if (!response.ok) return null;
    const user = (await response.json()) as Partial<SupabaseUser>;
    return typeof user.id === "string" && validId(user.id) ? { id: user.id } : null;
  } catch {
    return null;
  }
}

function validateAppearance(value: unknown): AppearanceInput | null {
  if (!value || typeof value !== "object" || Array.isArray(value)) return null;
  const input = value as Record<string, unknown>;
  const allowed = new Set(["avatarFrame", "banner", "hideBadge", "nicknameStyle"]);
  if (Object.keys(input).some((key) => !allowed.has(key))) return null;
  const output: AppearanceInput = {};
  if ("avatarFrame" in input) {
    if (input.avatarFrame !== null && (typeof input.avatarFrame !== "string" || input.avatarFrame.length > 80)) return null;
    output.avatarFrame = input.avatarFrame as string | null;
  }
  if ("banner" in input) {
    if (input.banner !== null && (typeof input.banner !== "string" || input.banner.length > 80)) return null;
    output.banner = input.banner as string | null;
  }
  if ("hideBadge" in input) {
    if (typeof input.hideBadge !== "boolean") return null;
    output.hideBadge = input.hideBadge;
  }
  if ("nicknameStyle" in input) {
    const style = input.nicknameStyle;
    if (!style || typeof style !== "object" || Array.isArray(style)) return null;
    const candidate = style as Record<string, unknown>;
    const effects = ["solid", "gradient", "rainbow", "neon", "fire", "ice", "lightning", "chrome", "glitch"];
    const colors = candidate.colors;
    if (!Array.isArray(colors) || colors.length < 1 || colors.length > 5 ||
        !colors.every((c) => typeof c === "string" && /^#[0-9a-f]{6}$/i.test(c)) ||
        typeof candidate.effect !== "string" || !effects.includes(candidate.effect) ||
        typeof candidate.speed !== "number" || candidate.speed < 0.1 || candidate.speed > 2 ||
        typeof candidate.intensity !== "number" || candidate.intensity < 0 || candidate.intensity > 1) return null;
    output.nicknameStyle = {
      colors: colors as string[],
      effect: candidate.effect as NonNullable<AppearanceInput["nicknameStyle"]>["effect"],
      speed: candidate.speed,
      intensity: candidate.intensity,
    };
  }
  return Object.keys(output).length > 0 ? output : null;
}

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const url = new URL(request.url);
    if (request.method === "GET" && url.pathname === "/health") return json({ status: "ok", service: "sever-customization" });
    if (url.pathname === "/v1/me/appearance" && request.method === "PUT") {
      const user = await authenticatedUser(request, env);
      if (!user) return json({ error: "unauthorized" }, 401);
      const rawLength = Number(request.headers.get("content-length") ?? 0);
      if (rawLength > 4096) return json({ error: "payload_too_large" }, 413);
      let payload: unknown;
      try {
        const bytes = await request.arrayBuffer();
        if (bytes.byteLength > 4096) return json({ error: "payload_too_large" }, 413);
        payload = JSON.parse(new TextDecoder().decode(bytes));
      } catch { return json({ error: "invalid_json" }, 400); }
      const appearance = validateAppearance(payload);
      if (!appearance) return json({ error: "invalid_appearance" }, 400);

      const supabaseUrl = env.SUPABASE_URL.replace(/\/$/, "");
      const headers = {
        apikey: env.SUPABASE_ANON_KEY,
        authorization: request.headers.get("authorization")!,
      };
      // Preserve fields omitted from this partial update. RLS still binds both
      // the read and write to the authenticated caller.
      const currentResponse = await fetch(
        `${supabaseUrl}/rest/v1/appearance_profiles?user_id=eq.${user.id}&select=avatar_frame,banner,nickname_style,hide_badge&limit=1`,
        { headers },
      );
      if (!currentResponse.ok) return json({ error: "storage_unavailable" }, 502);
      const currentRows = (await currentResponse.json()) as Array<Record<string, unknown>>;
      const current = currentRows[0] ?? {};

      // Forward the caller's JWT so Supabase RLS binds the write to auth.uid().
      const response = await fetch(`${env.SUPABASE_URL.replace(/\/$/, "")}/rest/v1/appearance_profiles?on_conflict=user_id`, {
        method: "POST",
        headers: {
          ...headers,
          "content-type": "application/json",
          prefer: "resolution=merge-duplicates,return=minimal",
        },
        body: JSON.stringify({
          user_id: user.id,
          avatar_frame: Object.hasOwn(appearance, "avatarFrame") ? appearance.avatarFrame : current.avatar_frame ?? null,
          banner: Object.hasOwn(appearance, "banner") ? appearance.banner : current.banner ?? null,
          nickname_style: appearance.nicknameStyle ?? current.nickname_style ?? null,
          hide_badge: appearance.hideBadge ?? current.hide_badge ?? false,
          updated_at: new Date().toISOString(),
        }),
      });
      return response.ok ? json({ status: "saved" }) : json({ error: "storage_unavailable" }, 502);
    }

    const profileMatch = url.pathname.match(/^\/v1\/profiles\/([0-9a-f-]+)$/i);
    if (profileMatch && request.method === "GET" && validId(profileMatch[1])) {
      const response = await fetch(
        `${env.SUPABASE_URL.replace(/\/$/, "")}/rest/v1/public_profiles?user_id=eq.${profileMatch[1]}&select=user_id,appearance,badges&limit=1`,
        { headers: { apikey: env.SUPABASE_ANON_KEY } },
      );
      if (!response.ok) return json({ error: "storage_unavailable" }, 502);
      const profiles = (await response.json()) as unknown[];
      return profiles.length ? json(profiles[0]) : json({ error: "not_found" }, 404);
    }
    return json({ error: "not_found" }, 404);
  },
} satisfies ExportedHandler<Env>;
