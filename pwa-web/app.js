(function () {
  "use strict";

  const STORAGE_KEY = "studysync_pwa_state_v1";
  const cfg = window.STUDYSYNC_CONFIG || {};
  const SUPABASE_URL = (cfg.SUPABASE_URL || "").replace(/\/+$/, "");
  const SUPABASE_KEY = cfg.SUPABASE_ANON_KEY || "";

  const STRINGS = {
    en: {
      appName: "Timetable Reminder",
      today: "Today",
      timetable: "Timetable",
      explore: "News & Venues",
      account: "Account",
      liveNow: "LIVE NOW",
      nextUp: "NEXT UP",
      allDone: "ALL DONE TODAY",
      freeDay: "NO CLASSES TODAY",
      streak: "Day Streak",
      best: "Best",
      freeze: "Freeze",
      campusNews: "Campus News & Announcements",
      noNews: "No active announcements right now.",
      freeVenues: "IFM Free Venues",
      freeVenuesDesc: "Empty halls, rooms, theatres & labs from live IFM schedules",
      freeRooms: "Free Venues",
      occupiedRooms: "Occupied",
      examCountdowns: "CAT & Exam Countdowns",
      addExam: "+ Add CAT / Exam",
      signIn: "Sign In",
      signUp: "Create Account",
      browseGuest: "Browse Timetable Without Login",
      signOut: "Sign Out",
      phoneOrEmail: "Phone Number or Email",
      password: "Password",
      fullName: "Full Name",
      programme: "Programme / Stream",
      university: "University",
      campus: "Campus",
      course: "Course",
      year: "Year",
      stream: "Stream",
      group: "Group",
      saveProg: "Load & Save Timetable",
      syncNow: "Sync Live Schedule",
      feedbackTitle: "Anonymous Feedback Box",
      feedbackSub: "Sent privately with no name, phone, or email.",
      feedbackHint: "Write your suggestion, timetable fix, or idea...",
      feedbackSend: "Send Anonymously",
      feedbackSent: "Thank you! Sent anonymously.",
      iosTip: "On iPhone Safari: tap Share ⬆ then 'Add to Home Screen' to install as an app.",
      officialBadge: "OFFICIAL",
      nextOfficialTestTitle: "Next Official Test",
      officialTestsLabel: "Official IFM Tests (Dec 12–21)",
      testWeekActive: "Test schedule (Dec 12–21) applied",
      suspendedTitle: "Official Timetable Paused",
      suspendedDefaultBody: "Official timetables are temporarily paused due to a technical issue. Personal exam countdowns remain untouched.",
      suspendedVenuesBody: "Campus Free Venues are paused while official timetables are suspended.",
      daysShort: ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"]
    },
    sw: {
      appName: "Kumbusho la Ratiba",
      today: "Leo",
      timetable: "Ratiba",
      explore: "Habari & Kumbi",
      account: "Akaunti",
      liveNow: "INAENDELEA SASA",
      nextUp: "KINACHOFUATA",
      allDone: "VIPINDI VYOTE TAYARI",
      freeDay: "HAKUNA VIPINDI LEO",
      streak: "Mfululizo",
      best: "Rekodi",
      freeze: "Kinga",
      campusNews: "Habari na Matangazo ya Chuo",
      noNews: "Hakuna matangazo kwa sasa.",
      freeVenues: "Kumbi Wazi za IFM",
      freeVenuesDesc: "Vyumba, kumbi na maabara zilizo wazi kutoka ratiba halisi za IFM",
      freeRooms: "Kumbi Wazi",
      occupiedRooms: "Zenye Vipindi",
      examCountdowns: "Hesabu ya CAT na Mitihani",
      addExam: "+ Ongeza CAT / Mtihani",
      signIn: "Ingia",
      signUp: "Fungua Akaunti",
      browseGuest: "Tazama Ratiba Bila Kuingia",
      signOut: "Ondoka",
      phoneOrEmail: "Namba ya Simu au Barua Pepe",
      password: "Neno la Siri",
      fullName: "Jina Kamili",
      programme: "Mkondo / Kozi",
      university: "Chuo Kikuu",
      campus: "Kampasi",
      course: "Kozi",
      year: "Mwaka",
      stream: "Mkondo",
      group: "Kundi",
      saveProg: "Pakia na Hifadhi Ratiba",
      syncNow: "Sawazisha Ratiba",
      feedbackTitle: "Kisanduku cha Maoni Siri",
      feedbackSub: "Unatuma kwa siri bila jina, namba wala barua pepe.",
      feedbackHint: "Andika wazo, pendekezo au marekebisho ya ratiba...",
      feedbackSend: "Tuma Bila Jina",
      feedbackSent: "Asante! Maoni yametumwa kwa siri.",
      iosTip: "Kwenye iPhone Safari: gusa Share ⬆ kisha 'Add to Home Screen' kuiweka kama app.",
      officialBadge: "RASMI",
      nextOfficialTestTitle: "Jaribio Linalofuata Rasmi",
      officialTestsLabel: "Majaribio Rasmi ya IFM (Des 12–21)",
      testWeekActive: "Ratiba ya majaribio (Des 12–21) imejumuishwa",
      suspendedTitle: "Ratiba Rasmi Imesitishwa kwa Muda",
      suspendedDefaultBody: "Ratiba rasmi zimesitishwa kwa muda kutokana na hitilafu ya kiufundi. Kazi zako binafsi ziko salama.",
      suspendedVenuesBody: "Kumbi wazi za chuo zimesimamishwa kwa muda wakati ratiba rasmi zikiwa zimesitishwa.",
      daysShort: ["Jtt", "Jnn", "Jtn", "Alh", "Ijm", "Jms", "Jmp"]
    }
  };

  function loadSaved() {
    try {
      return JSON.parse(localStorage.getItem(STORAGE_KEY) || "{}") || {};
    } catch (_) {
      return {};
    }
  }

  function saveState() {
    try {
      localStorage.setItem(
        STORAGE_KEY,
        JSON.stringify({
          lang: state.lang,
          session: state.session,
          profile: state.profile,
          programs: state.programs,
          timetables: state.timetables,
          announcements: state.announcements,
          exams: state.exams,
          doneOfficialKeys: state.doneOfficialKeys,
          suspension: state.suspension
        })
      );
    } catch (_) {}
  }

  function isoDayToday() {
    const d = new Date().getDay(); // 0=Sun..6=Sat
    return d === 0 ? 7 : d;
  }

  const saved = loadSaved();
  const savedSusp = saved.suspension && typeof saved.suspension === "object" ? saved.suspension : {};
  const state = {
    lang: saved.lang === "sw" ? "sw" : "en",
    tab: "today",
    selectedDay: isoDayToday(),
    authMode: "signin",
    session: saved.session || null,
    profile: saved.profile || {
      full_name: "",
      university: "IFM",
      campus: "Main Campus",
      course: "BEF",
      year_level: 2,
      stream: "BEF 2A",
      group_name: "G1",
      current_streak: 0,
      best_streak: 0,
      freeze_count: 0
    },
    programs: Array.isArray(saved.programs) ? saved.programs : [],
    timetables: savedSusp.isSuspended ? [] : (Array.isArray(saved.timetables) ? saved.timetables : []),
    announcements: Array.isArray(saved.announcements) ? saved.announcements : [],
    exams: Array.isArray(saved.exams) ? saved.exams : [],
    doneOfficialKeys: Array.isArray(saved.doneOfficialKeys) ? saved.doneOfficialKeys : [],
    suspension: {
      isSuspended: Boolean(savedSusp.isSuspended),
      suspensionMessage: String(savedSusp.suspensionMessage || ""),
      officialTestsEnabled: savedSusp.officialTestsEnabled !== false
    },
    ifmTestsCatalog: null,
    uniVenuesData: null,
    venueDay: isoDayToday(),
    venueSlot: "NOW",
    venueCategory: "ALL",
    venueQuery: "",
    showOccupied: false,
    toast: "",
    busy: false
  };

  const EXTERNAL_IFM_TEST_VENUES = new Set([
    "ECLB", "LH3", "LH4", "BSM1", "BSM2", "ENP", "KW",
    "UTL_H", "UTL_LR1", "UTL_LR2", "UTL_LR5"
  ]);

  function isIfmUser() {
    const u = String((state.profile && state.profile.university) || "").trim().toUpperCase();
    return u === "IFM" || u === "INSTITUTE OF FINANCE MANAGEMENT";
  }

  function isoDateForUpcomingDay(targetIsoDay) {
    const now = new Date();
    const todayIso = isoDayToday();
    const delta = (Number(targetIsoDay) - todayIso + 7) % 7;
    const target = new Date(now.getFullYear(), now.getMonth(), now.getDate() + delta);
    const y = target.getFullYear();
    const m = String(target.getMonth() + 1).padStart(2, "0");
    const d = String(target.getDate()).padStart(2, "0");
    return `${y}-${m}-${d}`;
  }

  function parseLocalTestMillis(dateStr, timeStr) {
    const [y, m, d] = String(dateStr || "").split("-").map((n) => parseInt(n, 10));
    const [hh, mm] = String(timeStr || "").split(":").map((n) => parseInt(n, 10));
    return new Date(y || 2026, (m || 12) - 1, d || 12, hh || 9, mm || 0, 0, 0).getTime();
  }

  function decodeVenueLegend(venues, legend) {
    if (!legend || !Array.isArray(venues)) return "";
    const out = [];
    const seen = new Set();
    for (const raw of venues) {
      const base = String(raw || "").split("[")[0].trim();
      const matchKey = Object.keys(legend).find((k) => k.toLowerCase() === base.toLowerCase());
      if (matchKey && legend[matchKey] && !seen.has(matchKey)) {
        seen.add(matchKey);
        out.push(`${matchKey} = ${legend[matchKey]}`);
      }
    }
    return out.join(" • ");
  }

  function getOfficialTestsForCurrentUser() {
    if (
      (state.suspension && (state.suspension.isSuspended || state.suspension.officialTestsEnabled === false)) ||
      !isIfmUser() ||
      !state.ifmTestsCatalog ||
      !Array.isArray(state.ifmTestsCatalog.tests)
    ) {
      return [];
    }
    const stream = String((state.profile && state.profile.stream) || "").trim().toLowerCase();
    if (!stream) return [];
    const legend = state.ifmTestsCatalog.venueLegend || {};
    const doneSet = new Set(state.doneOfficialKeys || []);
    return state.ifmTestsCatalog.tests
      .filter((item) => Array.isArray(item.streams) && item.streams.some((s) => String(s).trim().toLowerCase() === stream))
      .map((item) => {
        const key = `IFM_TEST|${item.date}|${item.startTime}|${item.courseCode}|${item.programGroup}`;
        return Object.assign({}, item, {
          key,
          dueMs: parseLocalTestMillis(item.date, item.startTime),
          dueIso: `${item.date}T${item.startTime}:00`,
          legendText: decodeVenueLegend(item.venues, legend),
          isDone: doneSet.has(key)
        });
      })
      .sort((a, b) => (a.dueMs - b.dueMs) || a.courseCode.localeCompare(b.courseCode));
  }

  async function loadIfmTestsCatalog() {
    if (state.ifmTestsCatalog) return;
    try {
      const res = await fetch("./ifm-tests.json");
      if (res.ok) {
        state.ifmTestsCatalog = await res.json();
        render();
      }
    } catch (_) {}
  }

  function escHtml(v) {
    return String(v == null ? "" : v)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;")
      .replace(/'/g, "&#39;");
  }

  function t() {
    return STRINGS[state.lang] || STRINGS.en;
  }

  function showToast(msg) {
    state.toast = msg;
    render();
    setTimeout(() => {
      if (state.toast === msg) {
        state.toast = "";
        render();
      }
    }, 3200);
  }

  function normalizePhoneToEmail(raw) {
    const trimmed = (raw || "").trim();
    if (!trimmed) return null;
    if (trimmed.includes("@")) return trimmed;
    const stripped = trimmed.replace(/[\s()\-]+/g, "");
    if (/[^0-9+]/.test(stripped.replace(/^\+/, ""))) return null;
    let norm = stripped;
    if (stripped.startsWith("+")) {
      norm = "+" + stripped.slice(1).replace(/\D/g, "");
    } else if (stripped.startsWith("00")) {
      norm = "+" + stripped.slice(2).replace(/\D/g, "");
    } else if (stripped.startsWith("0")) {
      const local = stripped.slice(1).replace(/\D/g, "");
      norm = local.length >= 8 && local.length <= 10 ? "+255" + local : "+" + local;
    } else {
      const digits = stripped.replace(/\D/g, "");
      norm = digits.length === 9 ? "+255" + digits : "+" + digits;
    }
    const digits = norm.replace(/\D/g, "");
    if (digits.length < 9 || digits.length > 15) return null;
    return `p_${digits}@phone.studysync.app`;
  }

  function matchesTargetStream(targetStream, userStream) {
    const tRaw = (targetStream || "").trim();
    if (!tRaw || tRaw.toUpperCase() === "ALL") return true;
    const uRaw = (userStream || "").trim();
    if (!uRaw) return false;
    return tRaw.split(",").some((part) => part.trim().toLowerCase() === uRaw.toLowerCase());
  }

  async function supaFetch(path, opts = {}) {
    if (!SUPABASE_URL || !SUPABASE_KEY) {
      throw new Error("Supabase configuration missing. Check GitHub Secrets and redeploy.");
    }
    const headers = Object.assign(
      {
        apikey: SUPABASE_KEY,
        "Content-Type": "application/json"
      },
      opts.headers || {}
    );
    if (state.session && state.session.access_token && !headers.Authorization) {
      headers.Authorization = `Bearer ${state.session.access_token}`;
    } else if (!headers.Authorization) {
      headers.Authorization = `Bearer ${SUPABASE_KEY}`;
    }
    const res = await fetch(`${SUPABASE_URL}${path}`, Object.assign({}, opts, { headers }));
    const text = await res.text();
    let json = null;
    try { json = text ? JSON.parse(text) : null; } catch (_) {}
    if (!res.ok) {
      const msg = (json && (json.error_description || json.msg || json.message)) || `Request failed (${res.status})`;
      throw new Error(msg);
    }
    return json;
  }

  async function syncAllData() {
    if (!SUPABASE_URL || !SUPABASE_KEY) return;
    try {
      const progs = await supaFetch("/rest/v1/programs?is_active=eq.true&order=university.asc,campus.asc,course.asc,year_level.asc,stream.asc");
      if (Array.isArray(progs) && progs.length) {
        state.programs = progs;
      }

      if (state.session && state.session.user_id) {
        try {
          const profRows = await supaFetch(`/rest/v1/profiles?id=eq.${encodeURIComponent(state.session.user_id)}&select=*`);
          if (Array.isArray(profRows) && profRows[0]) {
            state.profile = Object.assign({}, state.profile, profRows[0]);
          }
        } catch (_) {}
      }

      const stream = state.profile.stream || "BEF 2A";
      const grp = state.profile.group_name || "ALL";
      const groupFilter = grp === "ALL" ? '("ALL")' : `("ALL","${grp.replace(/"/g, "")}")`;
      let verInfo = null;
      try {
        const verRows = await supaFetch(`/rest/v1/timetable_versions?stream=eq.${encodeURIComponent(stream)}&select=*`);
        if (Array.isArray(verRows) && verRows[0]) verInfo = verRows[0];
      } catch (_) {}

      const tt = await supaFetch(
        `/rest/v1/timetables?stream=eq.${encodeURIComponent(stream)}&group_name=in.${encodeURIComponent(groupFilter)}&order=day_of_week.asc,start_time.asc`
      );
      if (Array.isArray(tt)) {
        const usableTt = tt.filter(
          (row) => row && Number(row.day_of_week) >= 1 && Number(row.day_of_week) <= 7 &&
            String(row.course_code || "").toUpperCase() !== "SUSPENDED"
        );
        const placeholderRow = tt.find(
          (row) => row && (Number(row.day_of_week) <= 0 || String(row.course_code || "").toUpperCase() === "SUSPENDED")
        );
        const suspended = Boolean(
          (verInfo && verInfo.is_suspended === true) ||
          placeholderRow ||
          (verInfo && usableTt.length === 0)
        );
        if (suspended) {
          state.timetables = [];
          state.uniVenuesData = null;
          state.suspension = {
            isSuspended: true,
            suspensionMessage: String(
              (verInfo && verInfo.suspension_message) ||
              (placeholderRow && placeholderRow.course_name) ||
              t().suspendedDefaultBody
            ),
            officialTestsEnabled: verInfo ? (verInfo.official_tests_enabled !== false) : false
          };
        } else {
          state.timetables = usableTt;
          state.suspension = {
            isSuspended: false,
            suspensionMessage: "",
            officialTestsEnabled: verInfo ? (verInfo.official_tests_enabled !== false) : true
          };
        }
      } else if (verInfo && verInfo.is_suspended === true) {
        state.timetables = [];
        state.uniVenuesData = null;
        state.suspension = {
          isSuspended: true,
          suspensionMessage: String(verInfo.suspension_message || t().suspendedDefaultBody),
          officialTestsEnabled: verInfo.official_tests_enabled !== false
        };
      }

      const nowMs = Date.now();
      const news = await supaFetch("/rest/v1/announcements?is_active=eq.true&order=created_at_millis.desc&limit=40");
      if (Array.isArray(news)) {
        const uni = (state.profile.university || "").toUpperCase();
        state.announcements = news.filter((a) => {
          const notExpired = !a.expires_at_millis || a.expires_at_millis > nowMs;
          const uniOk = !a.target_university || a.target_university === "ALL" || a.target_university.toUpperCase() === uni;
          const streamOk = matchesTargetStream(a.target_stream, stream);
          return notExpired && uniOk && streamOk;
        });
      }

      saveState();
      render();
    } catch (e) {
      showToast(e.message || "Offline mode");
    }
  }

  async function loadFreeVenuesForUniversity() {
    if (!SUPABASE_URL || !SUPABASE_KEY || !isIfmUser()) return;
    if (state.suspension && state.suspension.isSuspended) {
      state.uniVenuesData = null;
      render();
      return;
    }
    try {
      const uniStreams = state.programs
        .filter((p) => String(p.university || "").trim().toUpperCase() === "IFM")
        .map((p) => p.stream);
      const uniqueStreams = [...new Set(uniStreams.length ? uniStreams : [state.profile.stream])];
      const allRows = [];
      for (let i = 0; i < uniqueStreams.length; i += 25) {
        const chunk = uniqueStreams.slice(i, i + 25).map((s) => `"${s.replace(/"/g, "")}"`).join(",");
        const rows = await supaFetch(`/rest/v1/timetables?stream=in.${encodeURIComponent(`(${chunk})`)}&select=stream,day_of_week,start_time,end_time,course_code,course_name,room`);
        if (Array.isArray(rows)) {
          allRows.push(
            ...rows.filter((r) => r && Number(r.day_of_week) >= 1 && Number(r.day_of_week) <= 7 && String(r.course_code || "").toUpperCase() !== "SUSPENDED")
          );
        }
      }
      state.uniVenuesData = allRows;
      render();
    } catch (e) {
      showToast(e.message || "Could not load IFM venues");
    }
  }

  function parseMinutes(hhmm) {
    const parts = String(hhmm || "").trim().split(":");
    const h = parseInt(parts[0], 10);
    const m = parseInt(parts[1], 10);
    if (isNaN(h) || isNaN(m)) return null;
    return h * 60 + m;
  }

  function formatDurationPwa(mins) {
    const m = Math.max(0, mins | 0);
    const hrs = Math.floor(m / 60);
    const rem = m % 60;
    if (state.lang === "sw") {
      if (hrs > 0 && rem > 0) return `saa ${hrs} dk ${rem}`;
      if (hrs > 0) return `saa ${hrs}`;
      return `dk ${rem}`;
    }
    if (hrs > 0 && rem > 0) return `${hrs}h ${rem}m`;
    if (hrs > 0) return `${hrs}h`;
    return `${rem}m`;
  }

  function canonicalizeIfmRoom(raw) {
    const cleaned = String(raw || "")
      .replace(/\*/g, "")
      .replace(/\s*\([^)]*\)\s*$/, "")
      .replace(/\s+/g, " ")
      .trim();
    if (!cleaned) return "";
    const up = cleaned.toUpperCase();
    const IGNORED = new Set(["", "TBA", "TO BE ANNOUNCED", "ONLINE", "VIRTUAL", "REMOTE", "NONE", "N/A", "-", "--", "OFF-CAMPUS", "NOT STATED", "UNASSIGNED"]);
    if (IGNORED.has(up)) return "";
    if (up === "F/H" || up === "FH" || up === "F / H" || up === "FUNCTION HALL") return "F/H";
    let m = up.match(/^TH[\s_-]+([A-Z])$/);
    if (m) return `TH_${m[1]}`;
    m = up.match(/^(?:IFM[\s_-]+)?MK[\s_-]*(\d+)$/);
    if (m) return `IFM_MK${m[1]}`;
    m = up.match(/^LAB[\s_-]*(\d+)$/);
    if (m) return `LAB_${m[1]}`;
    m = up.match(/^ROOM\s+(\d{2,4}[A-Z]?)$/);
    if (m) return m[1];
    return cleaned;
  }

  function classifyIfmRoom(name) {
    const up = String(name || "").toUpperCase();
    if (up === "F/H" || up.startsWith("TH_")) return "THEATRE";
    if (up.startsWith("IFM_MK")) return "HALL";
    if (up.startsWith("LAB_")) return "LAB";
    return "ROOM";
  }

  function computeVenues(rows, day, slotRange, category, query, ifmTestsCatalog) {
    const isNow = slotRange === "NOW";
    const nowD = new Date();
    const nowMin = nowD.getHours() * 60 + nowD.getMinutes();
    let sMin = nowMin;
    let eMin = nowMin;
    if (!isNow) {
      const [sStr, eStr] = slotRange.split("-");
      sMin = parseMinutes(sStr) || 600;
      eMin = parseMinutes(eStr) || 720;
    }

    const roomsMap = new Map();
    const byRoom = new Map();
    for (const r of rows || []) {
      const shielded = String(r.room || "").replace(/\bF\s*\/\s*H\b/gi, "__IFM_FH__");
      const tokens = shielded
        .split(/[/,;&]/)
        .map((x) => canonicalizeIfmRoom(x.replace(/__IFM_FH__/g, "F/H")))
        .filter(Boolean);
      for (const rm of tokens) {
        const key = rm.toUpperCase();
        if (!roomsMap.has(key)) roomsMap.set(key, rm);
        if (r.day_of_week === day) {
          if (!byRoom.has(key)) byRoom.set(key, []);
          byRoom.get(key).push(r);
        }
      }
    }

    let hasTestScheduleApplied = false;
    if (ifmTestsCatalog && Array.isArray(ifmTestsCatalog.tests)) {
      const targetIso = isoDateForUpcomingDay(day);
      const startIso = ifmTestsCatalog.dateRangeStart || "2026-12-12";
      const endIso = ifmTestsCatalog.dateRangeEnd || "2026-12-21";
      if (targetIso >= startIso && targetIso <= endIso) {
        const dayTests = ifmTestsCatalog.tests.filter((item) => item.date === targetIso);
        if (dayTests.length) {
          hasTestScheduleApplied = true;
          for (const test of dayTests) {
            for (const rawVenue of test.venues || []) {
              const base = String(rawVenue || "").split("[")[0].trim();
              if (!base || EXTERNAL_IFM_TEST_VENUES.has(base.toUpperCase())) continue;
              const rm = canonicalizeIfmRoom(base);
              if (!rm) continue;
              const key = rm.toUpperCase();
              if (!roomsMap.has(key)) roomsMap.set(key, rm);
              if (!byRoom.has(key)) byRoom.set(key, []);
              byRoom.get(key).push({
                stream: test.programGroup,
                day_of_week: day,
                start_time: test.startTime,
                end_time: test.endTime,
                course_code: `${test.courseCode} (Test)`,
                course_name: test.courseName,
                room: rm
              });
            }
          }
        }
      }
    }

    const q = (query || "").trim().toLowerCase();
    const catFilter = category || "ALL";
    const free = [];
    const occupied = [];

    for (const [key, name] of roomsMap.entries()) {
      const roomCat = classifyIfmRoom(name);
      if (catFilter !== "ALL" && roomCat !== catFilter) continue;

      const list = (byRoom.get(key) || []).sort((a, b) => (parseMinutes(a.start_time) || 0) - (parseMinutes(b.start_time) || 0));
      const busy = list.find((s) => {
        const a = parseMinutes(s.start_time);
        const b = parseMinutes(s.end_time);
        if (a == null || b == null) return false;
        return isNow ? (a <= nowMin && b > nowMin) : (a < eMin && b > sMin);
      });
      if (busy) {
        if (!q || name.toLowerCase().includes(q) || (busy.course_code || "").toLowerCase().includes(q)) {
          occupied.push({ name, cat: roomCat, until: busy.end_time, label: `${busy.course_code || busy.course_name} (${busy.stream})` });
        }
      } else {
        const refMin = isNow ? nowMin : eMin;
        const next = list.find((s) => {
          const st = parseMinutes(s.start_time);
          return st != null && (isNow ? st > nowMin : st >= eMin);
        });
        const nextStart = next ? parseMinutes(next.start_time) : null;
        const freeMins = nextStart != null ? Math.max(0, nextStart - refMin) : null;
        if (!q || name.toLowerCase().includes(q)) {
          free.push({
            name,
            cat: roomCat,
            freeUntil: next ? next.start_time : null,
            freeForMinutes: freeMins,
            isTight: freeMins != null && freeMins < 30,
            nextLabel: next ? `${next.course_code || next.course_name} (${next.stream})` : ""
          });
        }
      }
    }
    free.sort((a, b) => {
      if (a.isTight !== b.isTight) return a.isTight ? 1 : -1;
      if ((a.freeUntil == null) !== (b.freeUntil == null)) return a.freeUntil == null ? -1 : 1;
      const dA = a.freeForMinutes == null ? 99999 : a.freeForMinutes;
      const dB = b.freeForMinutes == null ? 99999 : b.freeForMinutes;
      if (dA !== dB) return dB - dA;
      return a.name.localeCompare(b.name);
    });
    occupied.sort((a, b) => a.name.localeCompare(b.name));
    return { free, occupied, total: roomsMap.size, hasTestScheduleApplied };
  }

  function nowHHmm() {
    const d = new Date();
    return `${String(d.getHours()).padStart(2, "0")}:${String(d.getMinutes()).padStart(2, "0")}`;
  }

  function formatCountdown(dueIso) {
    const ms = new Date(dueIso).getTime() - Date.now();
    if (isNaN(ms)) return "";
    if (ms < 0) return state.lang === "sw" ? "Imepita muda" : "Past due";
    const hrs = Math.floor(ms / 3600000);
    if (hrs < 1) return "< 1h";
    if (hrs < 24) return `${hrs}h left`;
    const days = Math.floor(hrs / 24);
    return `${days}d ${hrs % 24}h`;
  }

  function isIosBrowserNotStandalone() {
    const ua = window.navigator.userAgent || "";
    const isIos = /iPad|iPhone|iPod/.test(ua) || (navigator.platform === "MacIntel" && navigator.maxTouchPoints > 1);
    const standalone = window.navigator.standalone === true || window.matchMedia("(display-mode: standalone)").matches;
    return isIos && !standalone;
  }

  function renderSuspensionCard(msgOverride) {
    const s = t();
    if (!state.suspension || !state.suspension.isSuspended) return "";
    const msg = msgOverride || state.suspension.suspensionMessage || s.suspendedDefaultBody;
    return `
      <div class="card" style="border-color:rgba(225,112,85,0.5); background:rgba(225,112,85,0.08);">
        <span class="pill urgent">⚠️ ${escHtml(s.suspendedTitle)}</span>
        <div style="font-size:13px; margin-top:8px; line-height:1.45;">${escHtml(msg)}</div>
      </div>
    `;
  }

  function renderTodayTab() {
    const s = t();
    const todayIso = isoDayToday();
    const nowTime = nowHHmm();
    const todayClasses = state.timetables.filter((x) => x.day_of_week === todayIso).sort((a, b) => a.start_time.localeCompare(b.start_time));
    const live = todayClasses.find((c) => c.start_time <= nowTime && c.end_time > nowTime);
    const next = todayClasses.find((c) => c.start_time > nowTime);
    const heroItem = live || next;

    const nowMs = Date.now();
    const upcomingTests = getOfficialTestsForCurrentUser().filter((item) => !item.isDone && item.dueMs > nowMs);
    const nextTest = upcomingTests[0] || null;

    const newsHtml = state.announcements.length
      ? state.announcements.slice(0, 4).map((a) => `
          <div class="card" style="padding:12px 14px; margin-bottom:8px;">
            <div class="row between">
              <span class="pill ${a.priority === "URGENT" ? "urgent" : ""}">${escHtml(a.priority === "URGENT" ? "URGENT" : "NOTICE")}</span>
              <span style="font-size:11px; color:var(--muted);">${escHtml(a.target_stream || "ALL")}</span>
            </div>
            <div style="font-weight:700; margin-top:6px; font-size:14px;">${escHtml(a.title)}</div>
            <div style="font-size:12px; color:var(--muted); margin-top:4px; line-height:1.45;">${escHtml(a.message)}</div>
          </div>`).join("")
      : `<div class="card"><p class="subtitle">${escHtml(s.noNews)}</p></div>`;

    return `
      ${isIosBrowserNotStandalone() ? `<div class="ios-banner">🍏 ${escHtml(s.iosTip)}</div>` : ""}

      <div class="card row between">
        <div>
          <div style="font-weight:800; font-size:16px;">🔥 ${escHtml(String(state.profile.current_streak || 0))}-Day ${escHtml(s.streak)}</div>
          <div class="subtitle">${escHtml(s.best)}: ${escHtml(String(state.profile.best_streak || 0))}d • ❄️ ${escHtml(s.freeze)}: ${escHtml(String(state.profile.freeze_count || 0))}/2</div>
        </div>
        <button class="btn secondary" data-action="sync" ${state.busy ? "disabled" : ""}>${escHtml(state.busy ? "..." : s.syncNow)}</button>
      </div>

      ${renderSuspensionCard()}

      <div class="card hero">
        <span class="pill ${live ? "green" : ""}">${escHtml(live ? s.liveNow : heroItem ? s.nextUp : todayClasses.length ? s.allDone : s.freeDay)}</span>
        ${heroItem ? `
          <h2 style="margin:10px 0 4px; font-size:19px;">${escHtml(heroItem.course_name)}</h2>
          <div style="font-size:13px; color:var(--muted);">${escHtml(heroItem.course_code || "")} • ${escHtml(heroItem.type || "Lecture")}</div>
          <div class="row" style="margin-top:10px; font-size:13px; font-weight:700;">
            <span>🕒 ${escHtml(heroItem.start_time)} – ${escHtml(heroItem.end_time)}</span>
            ${heroItem.room ? `<span>📍 ${escHtml(heroItem.room)}</span>` : ""}
          </div>
        ` : `<p class="subtitle" style="margin-top:10px; font-size:13px;">${escHtml(state.profile.stream)} • ${escHtml(state.profile.group_name)}</p>`}
      </div>

      ${nextTest ? `
        <div class="card" style="cursor:pointer; border-color:rgba(225,112,85,0.45); background:rgba(225,112,85,0.08);" data-nav="explore">
          <div class="row between">
            <span class="pill urgent">📝 ${escHtml(s.nextOfficialTestTitle)} • ${escHtml(s.officialBadge)}</span>
            <span class="pill urgent">${escHtml(formatCountdown(nextTest.dueIso))}</span>
          </div>
          <div style="font-weight:800; margin-top:8px; font-size:15px;">${escHtml(nextTest.courseCode)} — ${escHtml(nextTest.courseName)}</div>
          <div class="subtitle" style="margin-top:4px;">📅 ${escHtml(nextTest.date)} • ${escHtml(nextTest.startTime)}–${escHtml(nextTest.endTime)} • 📍 ${escHtml((nextTest.venues || []).slice(0, 3).join(", "))}${(nextTest.venues || []).length > 3 ? ` (+${nextTest.venues.length - 3})` : ""}</div>
        </div>
      ` : ""}

      <div class="row between">
        <strong>${escHtml(s.today)} (${todayClasses.length})</strong>
        <button class="chip" data-nav="timetable">${escHtml(s.timetable)} →</button>
      </div>

      ${todayClasses.length ? todayClasses.map((c) => `
        <div class="card session-card">
          <div class="time-box">
            <strong>${escHtml(c.start_time)}</strong>
            <span>${escHtml(c.end_time)}</span>
          </div>
          <div style="flex:1; min-width:0;">
            <div style="font-weight:700; font-size:14px;">${escHtml(c.course_name)}</div>
            <div class="subtitle">${escHtml([c.type, c.room ? "Room " + c.room : "", c.lecturer].filter(Boolean).join(" • "))}</div>
          </div>
        </div>`).join("") : `<div class="card"><p class="subtitle">${escHtml(s.freeDay)}</p></div>`}

      <div style="margin-top:4px;"><strong>📢 ${escHtml(s.campusNews)}</strong></div>
      ${newsHtml}
    `;
  }

  function renderTimetableTab() {
    const s = t();
    const list = state.timetables.filter((x) => x.day_of_week === state.selectedDay).sort((a, b) => a.start_time.localeCompare(b.start_time));
    return `
      ${renderSuspensionCard()}
      <div class="chip-scroll">
        ${s.daysShort.map((lbl, idx) => {
          const dayNum = idx + 1;
          return `<button class="chip ${state.selectedDay === dayNum ? "active" : ""}" data-day="${dayNum}">${escHtml(lbl)}</button>`;
        }).join("")}
      </div>
      ${list.length ? list.map((c) => `
        <div class="card session-card">
          <div class="time-box">
            <strong>${escHtml(c.start_time)}</strong>
            <span>${escHtml(c.end_time)}</span>
          </div>
          <div style="flex:1; min-width:0;">
            <span class="pill">${escHtml(c.type || "Lecture")}</span>
            <div style="font-weight:700; font-size:15px; margin-top:6px;">${escHtml(c.course_name)}</div>
            <div class="subtitle">${escHtml([c.course_code, c.room ? "Room " + c.room : "", c.lecturer].filter(Boolean).join(" • "))}</div>
          </div>
        </div>`).join("") : `<div class="card"><p class="subtitle">${escHtml(s.freeDay)}</p></div>`}
    `;
  }

  function renderExploreTab() {
    const s = t();
    const isSuspended = Boolean(state.suspension && state.suspension.isSuspended);
    const showIfmVenues = isIfmUser();
    const venues = (!isSuspended && showIfmVenues && (state.uniVenuesData || state.ifmTestsCatalog))
      ? computeVenues(state.uniVenuesData || [], state.venueDay, state.venueSlot, state.venueCategory, state.venueQuery, state.ifmTestsCatalog)
      : null;
    const officialTests = getOfficialTestsForCurrentUser();
    const windows = [
      { id: "NOW", label: `${state.lang === "sw" ? "Sasa" : "Now"} (${nowHHmm()})` },
      { id: "08:00-10:00", label: "08:00-10:00" },
      { id: "10:00-12:00", label: "10:00-12:00" },
      { id: "12:00-14:00", label: "12:00-14:00" },
      { id: "14:00-16:00", label: "14:00-16:00" },
      { id: "16:00-18:00", label: "16:00-18:00" },
      { id: "18:00-20:00", label: "18:00-20:00" }
    ];
    const cats = state.lang === "sw"
      ? [["ALL", "Zote"], ["ROOM", "Vyumba"], ["HALL", "Kumbi"], ["THEATRE", "Ukumbi Mkuu"], ["LAB", "Maabara"]]
      : [["ALL", "All"], ["ROOM", "Rooms"], ["HALL", "Halls"], ["THEATRE", "Theatres"], ["LAB", "Labs"]];

    return `
      ${showIfmVenues && isSuspended ? `
      <div class="card" style="border-color:rgba(225,112,85,0.5); background:rgba(225,112,85,0.08);">
        <span class="pill urgent">⏸️ ${escHtml(s.freeVenues)}</span>
        <p class="subtitle" style="margin-top:8px;">${escHtml(state.suspension.suspensionMessage || s.suspendedVenuesBody)}</p>
      </div>
      ` : showIfmVenues ? `
      <div class="card">
        <div class="row between">
          <div>
            <strong>🏛️ ${escHtml(s.freeVenues)}</strong>
            <div class="subtitle">${escHtml(s.freeVenuesDesc)}</div>
          </div>
          <button class="btn secondary" data-action="load-venues">${venues ? "↻" : "Load"}</button>
        </div>

        <div class="chip-scroll" style="margin-top:10px;">
          ${s.daysShort.map((lbl, idx) => `<button class="chip ${state.venueDay === idx + 1 ? "active" : ""}" data-vday="${idx + 1}">${escHtml(lbl)}</button>`).join("")}
        </div>
        <div class="chip-scroll" style="margin-top:6px;">
          ${windows.map((w) => `<button class="chip ${state.venueSlot === w.id ? "active" : ""}" data-vslot="${w.id}">${escHtml(w.label)}</button>`).join("")}
        </div>
        <div class="chip-scroll" style="margin-top:6px;">
          ${cats.map(([cid, clbl]) => `<button class="chip ${state.venueCategory === cid ? "active" : ""}" data-vcat="${cid}">${escHtml(clbl)}</button>`).join("")}
        </div>
        <input class="input" id="venueSearch" placeholder="Search hall/room..." value="${escHtml(state.venueQuery)}" style="margin-top:8px;" />

        ${venues ? `
          ${venues.hasTestScheduleApplied ? `<div style="margin-top:8px;"><span class="pill urgent">📅 ${escHtml(s.testWeekActive)}</span></div>` : ""}
          <div class="row between" style="margin-top:10px;">
            <span class="pill green">${escHtml(s.freeRooms)} (${venues.free.length})</span>
            <button class="chip" data-action="toggle-occ">${escHtml(s.occupiedRooms)} (${venues.occupied.length})</button>
          </div>
          <div style="margin-top:8px; display:flex; flex-direction:column; gap:6px; max-height:240px; overflow:auto;">
            ${venues.free.map((v) => {
              const durText = v.freeForMinutes != null
                ? (v.isTight
                    ? (state.lang === "sw" ? `⚠ Kipindi baada ya ${formatDurationPwa(v.freeForMinutes)}` : `⚠ Next class in ${formatDurationPwa(v.freeForMinutes)}`)
                    : (state.lang === "sw" ? `Wazi kwa ${formatDurationPwa(v.freeForMinutes)} (hadi ${v.freeUntil})` : `Free for ${formatDurationPwa(v.freeForMinutes)} (until ${v.freeUntil})`))
                : (state.lang === "sw" ? "Wazi siku nzima" : "Free rest of the day");
              return `
              <div style="padding:10px 12px; border-radius:12px; background:var(--surface); border:1px solid var(--card-border);">
                <div class="row between">
                  <strong>${v.isTight ? "🟠" : "🟢"} ${escHtml(v.name)}</strong>
                  <span class="pill" style="font-size:10px;">${escHtml(v.cat)}</span>
                </div>
                <div class="subtitle">${escHtml(durText)}${v.nextLabel ? ` • ${escHtml(v.nextLabel)}` : ""}</div>
              </div>`;
            }).join("") || `<div class="subtitle">No free rooms match filter.</div>`}
            ${state.showOccupied ? venues.occupied.map((v) => `
              <div style="padding:10px 12px; border-radius:12px; background:var(--surface); border:1px solid var(--card-border); opacity:0.8;">
                <strong>🔴 ${escHtml(v.name)}</strong>
                <div class="subtitle">Busy until ${escHtml(v.until)} • ${escHtml(v.label)}</div>
              </div>`).join("") : ""}
          </div>
        ` : ""}
      </div>
      ` : ""}

      <div class="card">
        <div class="row between">
          <strong>⏳ ${escHtml(s.examCountdowns)}</strong>
          <button class="btn secondary" data-action="add-exam">${escHtml(s.addExam)}</button>
        </div>
        <div style="margin-top:10px; display:flex; flex-direction:column; gap:8px;">
          ${officialTests.length ? `<div class="subtitle" style="font-weight:700; margin-top:2px;">📋 ${escHtml(s.officialTestsLabel)}</div>` : ""}
          ${officialTests.map((ot) => `
            <div class="row between" style="padding:10px 12px; border-radius:12px; background:var(--surface); border:1px solid var(--card-border); opacity:${ot.isDone ? "0.6" : "1"};">
              <div style="flex:1; min-width:0;">
                <div class="row" style="gap:6px; flex-wrap:wrap;">
                  <span class="pill green">${escHtml(s.officialBadge)}</span>
                  <span class="pill urgent">CAT • ${escHtml(formatCountdown(ot.dueIso))}</span>
                </div>
                <div style="font-weight:700; margin-top:6px; text-decoration:${ot.isDone ? "line-through" : "none"};">${escHtml(ot.courseCode)} — ${escHtml(ot.courseName)}</div>
                <div class="subtitle" style="margin-top:3px;">📅 ${escHtml(ot.date)} • ${escHtml(ot.startTime)}–${escHtml(ot.endTime)}</div>
                <div class="subtitle" style="margin-top:2px; line-height:1.4;">📍 ${escHtml((ot.venues || []).join(", "))}</div>
                ${ot.legendText ? `<div class="subtitle" style="margin-top:3px; color:var(--primary); line-height:1.35;">${escHtml(ot.legendText)}</div>` : ""}
              </div>
              <button class="chip ${ot.isDone ? "active" : ""}" style="min-height:36px; padding:6px 10px;" data-toggle-official="${escHtml(ot.key)}">${ot.isDone ? "✓" : "○"}</button>
            </div>`).join("")}
          ${state.exams.map((ex, i) => `
            <div class="row between" style="padding:10px 12px; border-radius:12px; background:var(--surface); border:1px solid var(--card-border);">
              <div>
                <span class="pill urgent">${escHtml(ex.type)} • ${escHtml(formatCountdown(ex.due))}</span>
                <div style="font-weight:700; margin-top:4px;">${escHtml(ex.title)}</div>
                <div class="subtitle">${escHtml(ex.course)} ${ex.venue ? "• Room " + escHtml(ex.venue) : ""}</div>
              </div>
              <button class="btn danger" style="min-height:36px; padding:6px 10px;" data-del-exam="${i}">✕</button>
            </div>`).join("")}
          ${(!officialTests.length && !state.exams.length) ? `<p class="subtitle" style="margin-top:8px;">Track upcoming CATs, Tests & UE Exams here.</p>` : ""}
        </div>
      </div>

      <div class="card">
        <strong>📢 ${escHtml(s.campusNews)}</strong>
        <div style="margin-top:10px; display:flex; flex-direction:column; gap:8px;">
          ${state.announcements.map((a) => `
            <div style="padding:10px 12px; border-radius:12px; background:var(--surface); border:1px solid var(--card-border);">
              <span class="pill ${a.priority === "URGENT" ? "urgent" : ""}">${escHtml(a.priority)}</span>
              <div style="font-weight:700; margin-top:4px;">${escHtml(a.title)}</div>
              <div class="subtitle" style="margin-top:4px;">${escHtml(a.message)}</div>
            </div>`).join("") || `<p class="subtitle">${escHtml(s.noNews)}</p>`}
        </div>
      </div>
    `;
  }

  function renderAccountTab() {
    const s = t();
    const streamsForUni = state.programs.filter((p) => !state.profile.university || p.university === state.profile.university);
    const universities = [...new Set(state.programs.map((p) => p.university))].sort();
    const campuses = [...new Set(streamsForUni.map((p) => p.campus))].sort();
    const courses = [...new Set(streamsForUni.filter((p) => p.campus === state.profile.campus).map((p) => p.course))].sort();
    const years = [...new Set(streamsForUni.filter((p) => p.campus === state.profile.campus && p.course === state.profile.course).map((p) => p.year_level))].sort((a, b) => a - b);
    const matchingStreams = streamsForUni.filter((p) => p.campus === state.profile.campus && p.course === state.profile.course && Number(p.year_level) === Number(state.profile.year_level));
    const currentProg = state.programs.find((p) => p.stream === state.profile.stream);
    const groups = (currentProg && Array.isArray(currentProg.available_groups) && currentProg.available_groups.length) ? currentProg.available_groups : ["ALL"];

    return `
      <div class="card row between">
        <strong>Language / Lugha</strong>
        <div class="row">
          <button class="chip ${state.lang === "en" ? "active" : ""}" data-lang="en">English</button>
          <button class="chip ${state.lang === "sw" ? "active" : ""}" data-lang="sw">Kiswahili</button>
        </div>
      </div>

      ${state.session ? `
        <div class="card row between">
          <div>
            <div style="font-weight:800;">${escHtml(state.profile.full_name || "Student")}</div>
            <div class="subtitle">${escHtml(state.profile.university)} • ${escHtml(state.profile.stream)} • ${escHtml(state.profile.group_name)}</div>
          </div>
          <button class="btn danger" data-action="signout">${escHtml(s.signOut)}</button>
        </div>
      ` : `
        <div class="card">
          <div class="row" style="margin-bottom:12px;">
            <button class="chip ${state.authMode === "signin" ? "active" : ""}" data-authmode="signin">${escHtml(s.signIn)}</button>
            <button class="chip ${state.authMode === "signup" ? "active" : ""}" data-authmode="signup">${escHtml(s.signUp)}</button>
          </div>
          ${state.authMode === "signup" ? `<div class="field"><label>${escHtml(s.fullName)}</label><input class="input" id="authName" placeholder="Asha Mohamed" /></div>` : ""}
          <div class="field"><label>${escHtml(s.phoneOrEmail)}</label><input class="input" id="authIdent" placeholder="0712 345 678 or email" /></div>
          <div class="field"><label>${escHtml(s.password)}</label><input class="input" id="authPass" type="password" placeholder="••••••" /></div>
          <button class="btn" style="width:100%;" data-action="submit-auth">${escHtml(state.authMode === "signin" ? s.signIn : s.signUp)}</button>
        </div>
      `}

      <div class="card">
        <strong style="display:block; margin-bottom:10px;">🎓 ${escHtml(s.programme)}</strong>
        <div class="field"><label>${escHtml(s.university)}</label>
          <select class="select" id="selUni">
            ${(universities.length ? universities : [state.profile.university]).map((u) => `<option value="${escHtml(u)}" ${u === state.profile.university ? "selected" : ""}>${escHtml(u)}</option>`).join("")}
          </select>
        </div>
        <div class="field"><label>${escHtml(s.campus)}</label>
          <select class="select" id="selCampus">
            ${(campuses.length ? campuses : [state.profile.campus]).map((c) => `<option value="${escHtml(c)}" ${c === state.profile.campus ? "selected" : ""}>${escHtml(c)}</option>`).join("")}
          </select>
        </div>
        <div class="grid-2">
          <div class="field"><label>${escHtml(s.course)}</label>
            <select class="select" id="selCourse">
              ${(courses.length ? courses : [state.profile.course]).map((c) => `<option value="${escHtml(c)}" ${c === state.profile.course ? "selected" : ""}>${escHtml(c)}</option>`).join("")}
            </select>
          </div>
          <div class="field"><label>${escHtml(s.year)}</label>
            <select class="select" id="selYear">
              ${(years.length ? years : [state.profile.year_level]).map((y) => `<option value="${y}" ${Number(y) === Number(state.profile.year_level) ? "selected" : ""}>Year ${y}</option>`).join("")}
            </select>
          </div>
        </div>
        <div class="grid-2">
          <div class="field"><label>${escHtml(s.stream)}</label>
            <select class="select" id="selStream">
              ${(matchingStreams.length ? matchingStreams : [{ stream: state.profile.stream, stream_label: state.profile.stream }]).map((p) => `<option value="${escHtml(p.stream)}" ${p.stream === state.profile.stream ? "selected" : ""}>${escHtml(p.stream)}</option>`).join("")}
            </select>
          </div>
          <div class="field"><label>${escHtml(s.group)}</label>
            <select class="select" id="selGroup">
              ${groups.map((g) => `<option value="${escHtml(g)}" ${g === state.profile.group_name ? "selected" : ""}>${escHtml(g)}</option>`).join("")}
            </select>
          </div>
        </div>
        <button class="btn" style="width:100%;" data-action="save-prog">${escHtml(s.saveProg)}</button>
      </div>

      <div class="card">
        <strong>🔒 ${escHtml(s.feedbackTitle)}</strong>
        <p class="subtitle" style="margin:4px 0 10px;">${escHtml(s.feedbackSub)}</p>
        <textarea class="textarea" id="fbMessage" placeholder="${escHtml(s.feedbackHint)}"></textarea>
        <button class="btn secondary" style="width:100%; margin-top:8px;" data-action="send-feedback">${escHtml(s.feedbackSend)}</button>
      </div>
    `;
  }

  function render() {
    const s = t();
    const root = document.getElementById("app");
    if (!root) return;

    let body = "";
    if (state.tab === "today") body = renderTodayTab();
    else if (state.tab === "timetable") body = renderTimetableTab();
    else if (state.tab === "explore") body = renderExploreTab();
    else body = renderAccountTab();

    root.innerHTML = `
      <main class="shell">
        <header class="header">
          <div>
            <h1 class="title">${escHtml(s.appName)}</h1>
            <p class="subtitle">${escHtml(state.profile.university)} • ${escHtml(state.profile.stream)} • ${escHtml(state.profile.group_name)}</p>
          </div>
          <span class="pill green">PWA Live</span>
        </header>
        ${body}
      </main>
      <nav class="bottom-nav">
        <div class="bottom-nav-inner">
          <button class="nav-item ${state.tab === "today" ? "active" : ""}" data-nav="today">🏠<span>${escHtml(s.today)}</span></button>
          <button class="nav-item ${state.tab === "timetable" ? "active" : ""}" data-nav="timetable">📅<span>${escHtml(s.timetable)}</span></button>
          <button class="nav-item ${state.tab === "explore" ? "active" : ""}" data-nav="explore">🏛️<span>${escHtml(s.explore)}</span></button>
          <button class="nav-item ${state.tab === "account" ? "active" : ""}" data-nav="account">👤<span>${escHtml(s.account)}</span></button>
        </div>
      </nav>
      ${state.toast ? `<div class="toast">${escHtml(state.toast)}</div>` : ""}
    `;
  }

  document.addEventListener("click", async (ev) => {
    const btn = ev.target.closest("[data-nav],[data-day],[data-vday],[data-vslot],[data-vcat],[data-lang],[data-authmode],[data-action],[data-del-exam],[data-toggle-official]");
    if (!btn) return;

    if (btn.dataset.nav) {
      state.tab = btn.dataset.nav;
      if (state.tab === "explore" && isIfmUser() && !state.uniVenuesData) loadFreeVenuesForUniversity();
      render();
      return;
    }
    if (btn.dataset.day) {
      state.selectedDay = Number(btn.dataset.day);
      render();
      return;
    }
    if (btn.dataset.vday) {
      state.venueDay = Number(btn.dataset.vday);
      render();
      return;
    }
    if (btn.dataset.vslot) {
      state.venueSlot = btn.dataset.vslot;
      render();
      return;
    }
    if (btn.dataset.vcat) {
      state.venueCategory = btn.dataset.vcat;
      render();
      return;
    }
    if (btn.dataset.lang) {
      state.lang = btn.dataset.lang;
      saveState();
      render();
      return;
    }
    if (btn.dataset.authmode) {
      state.authMode = btn.dataset.authmode;
      render();
      return;
    }
    if (btn.dataset.toggleOfficial) {
      const key = btn.dataset.toggleOfficial;
      const idx = state.doneOfficialKeys.indexOf(key);
      if (idx >= 0) state.doneOfficialKeys.splice(idx, 1);
      else state.doneOfficialKeys.push(key);
      saveState();
      render();
      return;
    }
    if (btn.dataset.delExam != null) {
      state.exams.splice(Number(btn.dataset.delExam), 1);
      saveState();
      render();
      return;
    }

    const action = btn.dataset.action;
    if (action === "sync") {
      state.busy = true; render();
      await syncAllData();
      state.busy = false; showToast("Synced!");
    } else if (action === "load-venues") {
      await loadFreeVenuesForUniversity();
    } else if (action === "toggle-occ") {
      state.showOccupied = !state.showOccupied;
      render();
    } else if (action === "add-exam") {
      const title = prompt("CAT / Exam Title (e.g. Midterm CAT 1):");
      if (!title) return;
      const course = prompt("Course Code / Name (e.g. EFU 07301):") || state.profile.course;
      const due = prompt("Date & Time (YYYY-MM-DD HH:mm):", "2026-12-20 09:00");
      if (!due) return;
      const venue = prompt("Venue / Room (optional):", "") || "";
      const type = (prompt("Type (CAT or UE_EXAM):", "CAT") || "CAT").toUpperCase();
      state.exams.push({ title: title.trim(), course: course.trim(), due: due.replace(" ", "T"), venue: venue.trim(), type });
      saveState();
      render();
    } else if (action === "save-prog") {
      saveState();
      await syncAllData();
      if (state.session && state.session.user_id) {
        try {
          await supaFetch(`/rest/v1/profiles?id=eq.${encodeURIComponent(state.session.user_id)}`, {
            method: "PATCH",
            body: JSON.stringify({
              university: state.profile.university,
              campus: state.profile.campus,
              course: state.profile.course,
              year_level: Number(state.profile.year_level),
              stream: state.profile.stream,
              group_name: state.profile.group_name
            })
          });
        } catch (_) {}
      }
      showToast("Programme updated!");
      state.tab = "timetable";
      render();
    } else if (action === "signout") {
      state.session = null;
      saveState();
      render();
    } else if (action === "submit-auth") {
      const identEl = document.getElementById("authIdent");
      const passEl = document.getElementById("authPass");
      const nameEl = document.getElementById("authName");
      const email = normalizePhoneToEmail(identEl ? identEl.value : "");
      const password = passEl ? passEl.value : "";
      if (!email || password.length < 6) {
        showToast("Enter valid phone/email and 6+ char password");
        return;
      }
      try {
        if (state.authMode === "signin") {
          const res = await supaFetch("/auth/v1/token?grant_type=password", {
            method: "POST",
            body: JSON.stringify({ email, password })
          });
          state.session = { access_token: res.access_token, user_id: res.user && res.user.id };
          saveState();
          await syncAllData();
          state.tab = "today";
          showToast("Signed in!");
        } else {
          const fullName = nameEl ? nameEl.value.trim() : "Student";
          const res = await supaFetch("/auth/v1/signup", {
            method: "POST",
            body: JSON.stringify({ email, password, data: { full_name: fullName } })
          });
          if (res.access_token && res.user) {
            state.session = { access_token: res.access_token, user_id: res.user.id };
            state.profile.full_name = fullName;
            saveState();
            await syncAllData();
            state.tab = "today";
            showToast("Account created!");
          } else {
            showToast("Account created! You can Sign In now.");
            state.authMode = "signin";
            render();
          }
        }
      } catch (e) {
        showToast(e.message);
      }
    } else if (action === "send-feedback") {
      const box = document.getElementById("fbMessage");
      const msg = box ? box.value.trim() : "";
      if (msg.length < 3) {
        showToast("Please write a short message first.");
        return;
      }
      try {
        await supaFetch("/rest/v1/feedback_messages", {
          method: "POST",
          headers: { Prefer: "return=minimal" },
          body: JSON.stringify({
            message: msg.slice(0, 1500),
            category: "Suggestion",
            university: state.profile.university || "ALL",
            stream: state.profile.stream || "ALL",
            app_version: "pwa-web",
            created_at_millis: Date.now()
          })
        });
        if (box) box.value = "";
        showToast(t().feedbackSent);
      } catch (e) {
        showToast(e.message || "Failed to send feedback.");
      }
    }
  });

  document.addEventListener("input", (ev) => {
    if (ev.target && ev.target.id === "venueSearch") {
      state.venueQuery = ev.target.value;
      render();
      const el = document.getElementById("venueSearch");
      if (el) { el.focus(); el.setSelectionRange(el.value.length, el.value.length); }
    }
  });

  document.addEventListener("change", (ev) => {
    const id = ev.target && ev.target.id;
    if (!id) return;
    if (id === "selUni") {
      state.profile.university = ev.target.value;
      const first = state.programs.find((p) => p.university === state.profile.university);
      if (first) {
        state.profile.campus = first.campus;
        state.profile.course = first.course;
        state.profile.year_level = first.year_level;
        state.profile.stream = first.stream;
        state.profile.group_name = (first.available_groups && first.available_groups[0]) || "ALL";
      }
      state.uniVenuesData = null;
      render();
    } else if (id === "selCampus") {
      state.profile.campus = ev.target.value;
      const first = state.programs.find((p) => p.university === state.profile.university && p.campus === state.profile.campus);
      if (first) {
        state.profile.course = first.course;
        state.profile.year_level = first.year_level;
        state.profile.stream = first.stream;
        state.profile.group_name = (first.available_groups && first.available_groups[0]) || "ALL";
      }
      render();
    } else if (id === "selCourse") {
      state.profile.course = ev.target.value;
      const first = state.programs.find((p) => p.university === state.profile.university && p.campus === state.profile.campus && p.course === state.profile.course);
      if (first) {
        state.profile.year_level = first.year_level;
        state.profile.stream = first.stream;
        state.profile.group_name = (first.available_groups && first.available_groups[0]) || "ALL";
      }
      render();
    } else if (id === "selYear") {
      state.profile.year_level = Number(ev.target.value);
      const first = state.programs.find((p) => p.university === state.profile.university && p.campus === state.profile.campus && p.course === state.profile.course && Number(p.year_level) === state.profile.year_level);
      if (first) {
        state.profile.stream = first.stream;
        state.profile.group_name = (first.available_groups && first.available_groups[0]) || "ALL";
      }
      render();
    } else if (id === "selStream") {
      state.profile.stream = ev.target.value;
      const prog = state.programs.find((p) => p.stream === state.profile.stream);
      state.profile.group_name = (prog && prog.available_groups && prog.available_groups[0]) || "ALL";
      render();
    } else if (id === "selGroup") {
      state.profile.group_name = ev.target.value;
      render();
    }
  });

  if ("serviceWorker" in navigator) {
    navigator.serviceWorker.register("./sw.js").catch(() => {});
  }

  render();
  loadIfmTestsCatalog();
  syncAllData();
})();
