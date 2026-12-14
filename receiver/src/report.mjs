const states = new Set(["PLAYING","PAUSED","STOPPED","BUFFERING","NO_SESSION","UNKNOWN","ACCESS_DENIED","ERROR"]);
const owners = new Set(["ZLINK","NONE","OTHER","UNKNOWN"]);
const signals = new Set(["NONE","CONNECTED","DISCONNECT","MAIN_AUDIO_START","MAIN_AUDIO_STOP","QF_MUSIC","OTHER"]);
const modes = new Set(["UNKNOWN","OTHER","carplay_wired","carplay_wireless"]);
export function sanitize(input) {
  if (!input || typeof input !== "object" || !/^[a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12}$/i.test(input.id ?? "") ||
      !Number.isInteger(input.sdk) || input.sdk < 1 || input.sdk > 100 ||
      !Array.isArray(input.events) || input.events.length > 120) throw Error("invalid");
  const lines = ["AUDI OEM DIAGNOSTIC v0.1", "ANDROID SDK: "+input.sdk, "CAN TRANSMISSION: DISABLED",
    "MEDIA SOURCE: UNVERIFIED", "EVENTS: "+input.events.length];
  for (const event of input.events) {
    if (!event || !states.has(event.state) || !Number.isInteger(event.sessions) ||
        event.sessions < 0 || event.sessions > 50 || typeof event.title !== "boolean" || typeof event.artist !== "boolean" || (event.trackChanged !== undefined && typeof event.trackChanged !== "boolean")) throw Error("invalid");
    if (event.owner !== undefined) {
      if (!owners.has(event.owner) || !signals.has(event.signal) || !modes.has(event.mode) ||
          typeof event.installed !== "boolean" || typeof event.listening !== "boolean" ||
          !Number.isInteger(event.zlinkSessions) || event.zlinkSessions < 0 || event.zlinkSessions > event.sessions) throw Error("invalid");
    }
    lines.push(event.state+" sessions="+event.sessions+" title="+event.title+" artist="+event.artist+" trackChanged="+(event.trackChanged===true)+(event.owner === undefined ? "" : " owner="+event.owner+" signal="+event.signal+" mode="+event.mode+" installed="+event.installed+" listening="+event.listening+" zlinkSessions="+event.zlinkSessions));
  }
  return {id:input.id, text:lines.join("\n")+"\n"};
}
