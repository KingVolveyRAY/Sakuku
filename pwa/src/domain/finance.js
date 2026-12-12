// Pure domain logic, formatters, payday cycle math, Indonesian holidays, schedules, savings goals, and backup v2 validation
// Kept dependency-free so it runs identically in browsers and Node.js unit tests.

export const TransactionType = Object.freeze({
  EXPENSE: "EXPENSE",
  INCOME: "INCOME",
  TRANSFER: "TRANSFER",
});

export const WalletType = Object.freeze({
  CASH: "CASH",
  BANK: "BANK",
  EWALLET: "EWALLET",
});

export const BudgetAlertLevel = Object.freeze({
  SAFE: "SAFE",
  WARNING: "WARNING",
  EXCEEDED: "EXCEEDED",
});

export const ThemeMode = Object.freeze({
  SYSTEM: "SYSTEM",
  LIGHT: "LIGHT",
  DARK: "DARK",
});

export const WeatherMood = Object.freeze({
  AUTO: "AUTO",
  CLEAR: "CLEAR",
  WINDY: "WINDY",
  RAINY: "RAINY",
  CLOUDY: "CLOUDY",
});

export const WEATHER_MOOD_OPTIONS = Object.freeze([
  { id: WeatherMood.AUTO, label: "Otomatis", icon: "sparkle" },
  { id: WeatherMood.CLEAR, label: "Cerah", icon: "sun" },
  { id: WeatherMood.WINDY, label: "Berangin", icon: "wind" },
  { id: WeatherMood.RAINY, label: "Hujan", icon: "rain" },
  { id: WeatherMood.CLOUDY, label: "Berawan", icon: "cloud" },
]);

export const DayTimePhase = Object.freeze({
  MORNING: "MORNING",
  NOON: "NOON",
  EVENING: "EVENING",
  NIGHT: "NIGHT",
});

export const AtmosphereCalculator = {
  phaseFromHour(hour) {
    const h = ((Math.trunc(Number(hour)) % 24) + 24) % 24;
    if (h >= 5 && h <= 10) return DayTimePhase.MORNING;
    if (h >= 11 && h <= 14) return DayTimePhase.NOON;
    if (h >= 15 && h <= 17) return DayTimePhase.EVENING;
    return DayTimePhase.NIGHT;
  },

  getPhaseMeta(phase, weatherMood = WeatherMood.AUTO) {
    const base = {
      [DayTimePhase.MORNING]: { greeting: "Selamat pagi,", timeLabel: "Pagi", defaultBadge: "Pagi Cerah", defaultIcon: "sunrise" },
      [DayTimePhase.NOON]: { greeting: "Selamat siang,", timeLabel: "Siang", defaultBadge: "Siang Terang", defaultIcon: "sun" },
      [DayTimePhase.EVENING]: { greeting: "Selamat sore,", timeLabel: "Sore", defaultBadge: "Senja Sore", defaultIcon: "sunset" },
      [DayTimePhase.NIGHT]: { greeting: "Selamat malam,", timeLabel: "Malam", defaultBadge: "Terang Bulan", defaultIcon: "moon" },
    }[phase] || { greeting: "Selamat malam,", timeLabel: "Malam", defaultBadge: "Terang Bulan", defaultIcon: "moon" };

    if (weatherMood === WeatherMood.WINDY) {
      return {
        ...base,
        phase,
        badgeLabel: phase === DayTimePhase.NIGHT ? "Malam · Angin Malam" : `${base.timeLabel} · Berangin`,
        iconKey: "wind",
      };
    }
    if (weatherMood === WeatherMood.RAINY) {
      return { ...base, phase, badgeLabel: `${base.timeLabel} · Hujan`, iconKey: "rain" };
    }
    if (weatherMood === WeatherMood.CLOUDY) {
      return { ...base, phase, badgeLabel: `${base.timeLabel} · Berawan`, iconKey: "cloud" };
    }
    if (weatherMood === WeatherMood.CLEAR) {
      return {
        ...base,
        phase,
        badgeLabel: phase === DayTimePhase.NIGHT ? "Malam · Terang Bulan" : `${base.timeLabel} · Cerah`,
        iconKey: phase === DayTimePhase.NIGHT ? "moon" : "sun",
      };
    }
    return {
      ...base,
      phase,
      badgeLabel: phase === DayTimePhase.NIGHT ? "Malam · Terang Bulan" : base.defaultBadge,
      iconKey: base.defaultIcon,
    };
  },

  nextWeatherMood(current) {
    const order = [WeatherMood.AUTO, WeatherMood.CLEAR, WeatherMood.WINDY, WeatherMood.RAINY, WeatherMood.CLOUDY];
    const idx = order.indexOf(current);
    return order[(idx + 1) % order.length];
  },
};

export const ScheduleCategory = Object.freeze({
  WORK: "WORK",
  MEETING: "MEETING",
  BILL: "BILL",
  PERSONAL: "PERSONAL",
});

export const ScheduleStatus = Object.freeze({
  UPCOMING: "UPCOMING",
  ON_TIME: "ON_TIME",
  LATE: "LATE",
  DONE: "DONE",
});

export const HolidayKind = Object.freeze({
  NATIONAL: "NATIONAL",
  JOINT_LEAVE: "JOINT_LEAVE",
  OBSERVANCE: "OBSERVANCE",
});

export const HOLIDAY_KIND_LABELS = Object.freeze({
  NATIONAL: "Libur nasional",
  JOINT_LEAVE: "Cuti bersama",
  OBSERVANCE: "Perayaan",
});

export const MAX_AMOUNT = 999_999_999_999;
const MAX_JSON_BYTES = 10 * 1024 * 1024;

export const FULL_MONTHS_ID = [
  "Januari", "Februari", "Maret", "April", "Mei", "Juni",
  "Juli", "Agustus", "September", "Oktober", "November", "Desember",
];

export const SHORT_MONTHS_ID = [
  "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
  "Jul", "Agu", "Sep", "Okt", "Nov", "Des",
];

const WEEKDAYS_ID = [
  "Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu",
];

export const SHORT_WEEKDAYS_ID = [
  "Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab",
];

export const DefaultSeedData = {
  wallets(now = Date.now()) {
    return [
      {
        id: "wallet_cash",
        name: "Tunai",
        type: WalletType.CASH,
        initialBalance: 0,
        colorToken: "emerald",
        iconKey: "wallet",
        isArchived: false,
        createdAt: now,
        updatedAt: now,
      },
      {
        id: "wallet_bank",
        name: "Rekening Bank",
        type: WalletType.BANK,
        initialBalance: 0,
        colorToken: "navy",
        iconKey: "bank",
        isArchived: false,
        createdAt: now + 1,
        updatedAt: now + 1,
      },
      {
        id: "wallet_ewallet",
        name: "E-Wallet",
        type: WalletType.EWALLET,
        initialBalance: 0,
        colorToken: "amber",
        iconKey: "ewallet",
        isArchived: false,
        createdAt: now + 2,
        updatedAt: now + 2,
      },
    ];
  },

  categories() {
    return [
      { id: "cat_food", name: "Makan & Minum", type: TransactionType.EXPENSE, iconKey: "food", colorToken: "amber", sortOrder: 1, isDefault: true },
      { id: "cat_transport", name: "Transportasi", type: TransactionType.EXPENSE, iconKey: "transport", colorToken: "blue", sortOrder: 2, isDefault: true },
      { id: "cat_shopping", name: "Belanja", type: TransactionType.EXPENSE, iconKey: "shopping", colorToken: "rose", sortOrder: 3, isDefault: true },
      { id: "cat_bills", name: "Tagihan & Utilitas", type: TransactionType.EXPENSE, iconKey: "bill", colorToken: "slate", sortOrder: 4, isDefault: true },
      { id: "cat_health", name: "Kesehatan", type: TransactionType.EXPENSE, iconKey: "health", colorToken: "emerald", sortOrder: 5, isDefault: true },
      { id: "cat_fun", name: "Hiburan", type: TransactionType.EXPENSE, iconKey: "fun", colorToken: "teal", sortOrder: 6, isDefault: true },
      { id: "cat_exp_other", name: "Lainnya", type: TransactionType.EXPENSE, iconKey: "other", colorToken: "slate", sortOrder: 7, isDefault: true },
      { id: "cat_salary", name: "Gaji", type: TransactionType.INCOME, iconKey: "salary", colorToken: "emerald", sortOrder: 1, isDefault: true },
      { id: "cat_sidejob", name: "Usaha / Sampingan", type: TransactionType.INCOME, iconKey: "sidejob", colorToken: "blue", sortOrder: 2, isDefault: true },
      { id: "cat_gift", name: "Bonus / Hadiah", type: TransactionType.INCOME, iconKey: "gift", colorToken: "amber", sortOrder: 3, isDefault: true },
      { id: "cat_inc_other", name: "Lainnya", type: TransactionType.INCOME, iconKey: "other", colorToken: "slate", sortOrder: 4, isDefault: true },
    ];
  },

  quickPresets() {
    return [
      {
        id: "preset_coffee",
        title: "Kopi",
        type: TransactionType.EXPENSE,
        amount: 18_000,
        categoryId: "cat_food",
        walletId: "wallet_ewallet",
        note: "Kopi harian",
        sortOrder: 1,
      },
      {
        id: "preset_lunch",
        title: "Makan Siang",
        type: TransactionType.EXPENSE,
        amount: 25_000,
        categoryId: "cat_food",
        walletId: "wallet_cash",
        note: "Makan siang",
        sortOrder: 2,
      },
      {
        id: "preset_parking",
        title: "Parkir",
        type: TransactionType.EXPENSE,
        amount: 5_000,
        categoryId: "cat_transport",
        walletId: "wallet_cash",
        note: "Parkir",
        sortOrder: 3,
      },
    ];
  },
};

const HOLIDAYS_ID = [
  // 2025
  { date: "2025-01-01", name: "Tahun Baru 2025 Masehi", kind: HolidayKind.NATIONAL },
  { date: "2025-01-27", name: "Isra Mikraj Nabi Muhammad SAW", kind: HolidayKind.NATIONAL },
  { date: "2025-01-28", name: "Cuti Bersama Tahun Baru Imlek", kind: HolidayKind.JOINT_LEAVE },
  { date: "2025-01-29", name: "Tahun Baru Imlek 2576 Kongzili", kind: HolidayKind.NATIONAL },
  { date: "2025-03-29", name: "Hari Suci Nyepi Tahun Baru Saka 1947", kind: HolidayKind.NATIONAL },
  { date: "2025-03-31", name: "Hari Raya Idul Fitri 1446 Hijriah", kind: HolidayKind.NATIONAL },
  { date: "2025-04-01", name: "Hari Raya Idul Fitri 1446 Hijriah", kind: HolidayKind.NATIONAL },
  { date: "2025-04-18", name: "Wafat Yesus Kristus", kind: HolidayKind.NATIONAL },
  { date: "2025-05-01", name: "Hari Buruh Internasional", kind: HolidayKind.NATIONAL },
  { date: "2025-05-12", name: "Hari Raya Waisak 2569 BE", kind: HolidayKind.NATIONAL },
  { date: "2025-05-29", name: "Kenaikan Yesus Kristus", kind: HolidayKind.NATIONAL },
  { date: "2025-06-01", name: "Hari Lahir Pancasila", kind: HolidayKind.NATIONAL },
  { date: "2025-06-06", name: "Hari Raya Idul Adha 1446 Hijriah", kind: HolidayKind.NATIONAL },
  { date: "2025-06-27", name: "Tahun Baru Islam 1447 Hijriah", kind: HolidayKind.NATIONAL },
  { date: "2025-08-17", name: "Hari Kemerdekaan Republik Indonesia", kind: HolidayKind.NATIONAL },
  { date: "2025-09-05", name: "Maulid Nabi Muhammad SAW", kind: HolidayKind.NATIONAL },
  { date: "2025-12-25", name: "Hari Raya Natal", kind: HolidayKind.NATIONAL },
  { date: "2025-12-26", name: "Cuti Bersama Hari Raya Natal", kind: HolidayKind.JOINT_LEAVE },
  { date: "2025-12-31", name: "Malam Tahun Baru", kind: HolidayKind.OBSERVANCE },

  // 2026
  { date: "2026-01-01", name: "Tahun Baru 2026 Masehi", kind: HolidayKind.NATIONAL },
  { date: "2026-01-16", name: "Isra Mikraj Nabi Muhammad SAW", kind: HolidayKind.NATIONAL },
  { date: "2026-02-16", name: "Cuti Bersama Tahun Baru Imlek", kind: HolidayKind.JOINT_LEAVE },
  { date: "2026-02-17", name: "Tahun Baru Imlek 2577 Kongzili", kind: HolidayKind.NATIONAL },
  { date: "2026-03-18", name: "Cuti Bersama Hari Suci Nyepi", kind: HolidayKind.JOINT_LEAVE },
  { date: "2026-03-19", name: "Hari Suci Nyepi Tahun Baru Saka 1948", kind: HolidayKind.NATIONAL },
  { date: "2026-03-20", name: "Cuti Bersama Idul Fitri 1447 H", kind: HolidayKind.JOINT_LEAVE },
  { date: "2026-03-21", name: "Hari Raya Idul Fitri 1447 Hijriah", kind: HolidayKind.NATIONAL },
  { date: "2026-03-22", name: "Hari Raya Idul Fitri 1447 Hijriah", kind: HolidayKind.NATIONAL },
  { date: "2026-03-23", name: "Cuti Bersama Idul Fitri 1447 H", kind: HolidayKind.JOINT_LEAVE },
  { date: "2026-03-24", name: "Cuti Bersama Idul Fitri 1447 H", kind: HolidayKind.JOINT_LEAVE },
  { date: "2026-04-03", name: "Wafat Yesus Kristus", kind: HolidayKind.NATIONAL },
  { date: "2026-04-05", name: "Kebangkitan Yesus Kristus (Paskah)", kind: HolidayKind.NATIONAL },
  { date: "2026-05-01", name: "Hari Buruh Internasional", kind: HolidayKind.NATIONAL },
  { date: "2026-05-14", name: "Kenaikan Yesus Kristus", kind: HolidayKind.NATIONAL },
  { date: "2026-05-15", name: "Cuti Bersama Kenaikan Yesus Kristus", kind: HolidayKind.JOINT_LEAVE },
  { date: "2026-05-27", name: "Hari Raya Idul Adha 1447 Hijriah", kind: HolidayKind.NATIONAL },
  { date: "2026-05-28", name: "Cuti Bersama Idul Adha 1447 H", kind: HolidayKind.JOINT_LEAVE },
  { date: "2026-05-31", name: "Hari Raya Waisak 2570 BE", kind: HolidayKind.NATIONAL },
  { date: "2026-06-01", name: "Hari Lahir Pancasila", kind: HolidayKind.NATIONAL },
  { date: "2026-06-16", name: "Tahun Baru Islam 1448 Hijriah", kind: HolidayKind.NATIONAL },
  { date: "2026-08-17", name: "Hari Kemerdekaan Republik Indonesia", kind: HolidayKind.NATIONAL },
  { date: "2026-08-25", name: "Maulid Nabi Muhammad SAW", kind: HolidayKind.NATIONAL },
  { date: "2026-12-24", name: "Cuti Bersama Natal (Malam Natal)", kind: HolidayKind.JOINT_LEAVE },
  { date: "2026-12-25", name: "Hari Raya Natal", kind: HolidayKind.NATIONAL },
  { date: "2026-12-31", name: "Malam Tahun Baru", kind: HolidayKind.OBSERVANCE },

  // 2027
  { date: "2027-01-01", name: "Tahun Baru 2027 Masehi", kind: HolidayKind.NATIONAL },
  { date: "2027-01-05", name: "Isra Mikraj Nabi Muhammad SAW", kind: HolidayKind.NATIONAL },
  { date: "2027-02-06", name: "Tahun Baru Imlek 2578 Kongzili", kind: HolidayKind.NATIONAL },
  { date: "2027-03-09", name: "Hari Suci Nyepi Tahun Baru Saka 1949", kind: HolidayKind.NATIONAL },
  { date: "2027-03-10", name: "Hari Raya Idul Fitri 1448 Hijriah", kind: HolidayKind.NATIONAL },
  { date: "2027-03-11", name: "Hari Raya Idul Fitri 1448 Hijriah", kind: HolidayKind.NATIONAL },
  { date: "2027-03-26", name: "Wafat Yesus Kristus", kind: HolidayKind.NATIONAL },
  { date: "2027-05-01", name: "Hari Buruh Internasional", kind: HolidayKind.NATIONAL },
  { date: "2027-05-06", name: "Kenaikan Yesus Kristus", kind: HolidayKind.NATIONAL },
  { date: "2027-05-17", name: "Hari Raya Idul Adha 1448 Hijriah", kind: HolidayKind.NATIONAL },
  { date: "2027-05-20", name: "Hari Raya Waisak 2571 BE", kind: HolidayKind.NATIONAL },
  { date: "2027-06-01", name: "Hari Lahir Pancasila", kind: HolidayKind.NATIONAL },
  { date: "2027-06-06", name: "Tahun Baru Islam 1449 Hijriah", kind: HolidayKind.NATIONAL },
  { date: "2027-08-15", name: "Maulid Nabi Muhammad SAW", kind: HolidayKind.NATIONAL },
  { date: "2027-08-17", name: "Hari Kemerdekaan Republik Indonesia", kind: HolidayKind.NATIONAL },
  { date: "2027-12-24", name: "Cuti Bersama Natal (Malam Natal)", kind: HolidayKind.JOINT_LEAVE },
  { date: "2027-12-25", name: "Hari Raya Natal", kind: HolidayKind.NATIONAL },
  { date: "2027-12-31", name: "Malam Tahun Baru", kind: HolidayKind.OBSERVANCE },
];

export const IndonesianHolidays = {
  forMonth(year, month1Based) {
    const prefix = `${year}-${String(month1Based).padStart(2, "0")}-`;
    return HOLIDAYS_ID.filter((h) => h.date.startsWith(prefix)).map((h) => ({
      ...h,
      day: Number(h.date.slice(8, 10)),
      label: HOLIDAY_KIND_LABELS[h.kind],
    }));
  },

  byDateMap(year, month1Based) {
    const map = new Map();
    for (const h of this.forMonth(year, month1Based)) {
      map.set(h.date, h);
    }
    return map;
  },
};

export const MoneyFormatter = {
  formatThousands(value) {
    const absInt = Math.trunc(Math.abs(value));
    const raw = String(absInt);
    if (raw.length <= 3) return raw;
    let out = "";
    let count = 0;
    for (let i = raw.length - 1; i >= 0; i--) {
      out = raw[i] + out;
      count++;
      if (count === 3 && i > 0) {
        out = "." + out;
        count = 0;
      }
    }
    return out;
  },

  formatRupiah(amount, showMask = false) {
    if (showMask) return "Rp ••••••";
    const num = Number(amount) || 0;
    const digits = this.formatThousands(num);
    return num < 0 ? `-Rp ${digits}` : `Rp ${digits}`;
  },

  formatSignedRupiah(amount, type, showMask = false) {
    if (showMask) {
      if (type === TransactionType.INCOME) return "+Rp ••••••";
      if (type === TransactionType.EXPENSE) return "-Rp ••••••";
      return "Rp ••••••";
    }
    const digits = this.formatThousands(amount);
    if (type === TransactionType.INCOME) return `+Rp ${digits}`;
    if (type === TransactionType.EXPENSE) return `-Rp ${digits}`;
    return `Rp ${digits}`;
  },

  parsePositiveRupiahInput(rawInput) {
    const digitsOnly = String(rawInput ?? "").replace(/\D+/g, "");
    if (!digitsOnly) return null;
    const parsed = Number(digitsOnly);
    if (!Number.isSafeInteger(parsed) || parsed <= 0 || parsed > MAX_AMOUNT) {
      return null;
    }
    return parsed;
  },

  parseNonNegativeRupiahInput(rawInput) {
    const digitsOnly = String(rawInput ?? "").replace(/\D+/g, "");
    if (!digitsOnly) return 0;
    const parsed = Number(digitsOnly);
    if (!Number.isSafeInteger(parsed) || parsed < 0 || parsed > MAX_AMOUNT) {
      return null;
    }
    return parsed;
  },

  sanitizeDigits(rawInput) {
    const digits = String(rawInput ?? "").replace(/\D+/g, "").replace(/^0+/, "");
    return digits ? digits.slice(0, 12) : "";
  },
};

export const DateFormatter = {
  pad2(n) {
    return String(n).padStart(2, "0");
  },

  localDateKey(ms) {
    const d = new Date(ms);
    return `${d.getFullYear()}-${this.pad2(d.getMonth() + 1)}-${this.pad2(d.getDate())}`;
  },

  dateKeyToEpochDay(dateKey) {
    const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(String(dateKey || ""));
    if (!m) return Math.floor(Date.now() / 86_400_000);
    return Math.floor(Date.UTC(Number(m[1]), Number(m[2]) - 1, Number(m[3])) / 86_400_000);
  },

  epochDayToDateKey(epochDay) {
    const d = new Date(Number(epochDay) * 86_400_000);
    return `${d.getUTCFullYear()}-${this.pad2(d.getUTCMonth() + 1)}-${this.pad2(d.getUTCDate())}`;
  },

  formatGreetingDate(ms = Date.now()) {
    const d = new Date(ms);
    return `${WEEKDAYS_ID[d.getDay()]}, ${d.getDate()} ${FULL_MONTHS_ID[d.getMonth()]}`;
  },

  getGreetingByHour(ms = Date.now()) {
    const h = new Date(ms).getHours();
    const phase = AtmosphereCalculator.phaseFromHour(h);
    return AtmosphereCalculator.getPhaseMeta(phase).greeting;
  },

  formatDayHeader(ms, nowMs = Date.now()) {
    const d = new Date(ms);
    const key = this.localDateKey(ms);
    const todayKey = this.localDateKey(nowMs);
    const yesterday = new Date(nowMs);
    yesterday.setDate(yesterday.getDate() - 1);
    const yesterdayKey = this.localDateKey(yesterday.getTime());

    if (key === todayKey) return "Hari Ini";
    if (key === yesterdayKey) return "Kemarin";
    return `${WEEKDAYS_ID[d.getDay()]}, ${d.getDate()} ${SHORT_MONTHS_ID[d.getMonth()]} ${d.getFullYear()}`;
  },

  formatShortDate(ms) {
    const d = new Date(ms);
    return `${SHORT_WEEKDAYS_ID[d.getDay()]}, ${d.getDate()} ${SHORT_MONTHS_ID[d.getMonth()]} ${d.getFullYear()}`;
  },

  formatDayBadgeFromKey(dateKey) {
    const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(String(dateKey || ""));
    if (!m) return { dow: "Min", day: "1" };
    const d = new Date(Number(m[1]), Number(m[2]) - 1, Number(m[3]));
    return { dow: SHORT_WEEKDAYS_ID[d.getDay()], day: String(d.getDate()) };
  },

  formatMonthTitle(year, month1Based) {
    return `${FULL_MONTHS_ID[month1Based - 1]} ${year}`;
  },

  formatTime(ms) {
    const d = new Date(ms);
    return `${this.pad2(d.getHours())}:${this.pad2(d.getMinutes())}`;
  },

  formatCsvDateTime(ms) {
    const d = new Date(ms);
    return `${d.getFullYear()}-${this.pad2(d.getMonth() + 1)}-${this.pad2(d.getDate())} ${this.pad2(d.getHours())}:${this.pad2(d.getMinutes())}`;
  },

  toDateInputValue(ms) {
    return this.localDateKey(ms);
  },

  fromDateInputPreservingTime(dateStr, originalMs) {
    const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(dateStr);
    if (!match) return originalMs;
    const orig = new Date(originalMs);
    const next = new Date(
      Number(match[1]),
      Number(match[2]) - 1,
      Number(match[3]),
      orig.getHours(),
      orig.getMinutes(),
      orig.getSeconds(),
      orig.getMilliseconds()
    );
    return next.getTime();
  },
};

export const ScheduleCalculator = {
  formatMinuteOfDay(min) {
    const safe = Math.min(1439, Math.max(0, Math.trunc(Number(min) || 0)));
    return `${DateFormatter.pad2(Math.floor(safe / 60))}:${DateFormatter.pad2(safe % 60)}`;
  },

  formatTimeRange(startMin, endMin) {
    return `${this.formatMinuteOfDay(startMin)} - ${this.formatMinuteOfDay(endMin)}`;
  },

  timeInputToMinute(timeStr, fallback = 540) {
    const m = /^(\d{1,2}):(\d{2})$/.exec(String(timeStr || ""));
    if (!m) return fallback;
    return Math.min(1439, Math.max(0, Number(m[1]) * 60 + Number(m[2])));
  },

  scheduleStartMillis(schedule) {
    const key = schedule.dateKey || DateFormatter.epochDayToDateKey(schedule.dateEpochDay);
    const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(key);
    if (!m) return Date.now();
    const h = Math.floor((schedule.startMinute || 0) / 60);
    const min = (schedule.startMinute || 0) % 60;
    return new Date(Number(m[1]), Number(m[2]) - 1, Number(m[3]), h, min, 0, 0).getTime();
  },

  computeStats(schedules, year = new Date().getFullYear(), month1Based = new Date().getMonth() + 1) {
    const totalCount = schedules.length;
    const completedCount = schedules.filter(
      (s) => s.status === ScheduleStatus.ON_TIME || s.status === ScheduleStatus.LATE || s.status === ScheduleStatus.DONE
    ).length;
    const onTimeCount = schedules.filter(
      (s) => s.status === ScheduleStatus.ON_TIME || s.status === ScheduleStatus.DONE
    ).length;
    const lateCount = schedules.filter((s) => s.status === ScheduleStatus.LATE).length;
    const upcomingCount = schedules.filter((s) => s.status === ScheduleStatus.UPCOMING).length;

    const completionPercent = totalCount === 0 ? 0 : Math.min(100, Math.round((completedCount / totalCount) * 100));
    const onTimePercent = completedCount === 0 ? 100 : Math.min(100, Math.round((onTimeCount / completedCount) * 100));

    const monthPrefix = `${year}-${DateFormatter.pad2(month1Based)}-`;
    const monthList = schedules.filter((s) => (s.dateKey || DateFormatter.epochDayToDateKey(s.dateEpochDay)).startsWith(monthPrefix));
    const unpaidBillsAmount = schedules
      .filter((s) => s.category === ScheduleCategory.BILL && s.status === ScheduleStatus.UPCOMING && s.amount > 0)
      .reduce((sum, s) => sum + s.amount, 0);

    return {
      totalCount,
      completedCount,
      onTimeCount,
      lateCount,
      upcomingCount,
      completionPercent,
      onTimePercent,
      monthSessions: monthList.length,
      unpaidBillsAmount,
    };
  },

  findNextUpcoming(schedules, nowMs = Date.now()) {
    const upcoming = schedules
      .filter((s) => s.status === ScheduleStatus.UPCOMING)
      .slice()
      .sort((a, b) => this.scheduleStartMillis(a) - this.scheduleStartMillis(b));
    return upcoming.find((s) => this.scheduleStartMillis(s) >= nowMs - 3_600_000) || upcoming[0] || null;
  },

  computeCountdownChipText(targetMs, nowMs = Date.now()) {
    const diffMin = Math.floor((targetMs - nowMs) / 60_000);
    if (diffMin <= 0) return "Mulai";
    if (diffMin < 60) return `${diffMin}m`;
    if (diffMin < 1440) return `${Math.floor(diffMin / 60)}j`;
    return `${Math.floor(diffMin / 1440)}h`;
  },

  computeCountdownReadable(targetMs, nowMs = Date.now()) {
    const diffMin = Math.floor((targetMs - nowMs) / 60_000);
    if (diffMin <= 0) return "Sedang berlangsung";
    if (diffMin < 60) return `${diffMin} menit lagi`;
    if (diffMin < 1440) {
      const h = Math.floor(diffMin / 60);
      const m = diffMin % 60;
      return m === 0 ? `${h} jam lagi` : `${h} jam ${m} menit lagi`;
    }
    return `${Math.floor(diffMin / 1440)} hari lagi`;
  },

  computeSavingsProgress(goals) {
    return goals.map((goal) => {
      const percentage = goal.targetAmount <= 0 ? 0 : Math.min(100, Math.round((goal.currentAmount / goal.targetAmount) * 100));
      const remainingAmount = Math.max(0, goal.targetAmount - goal.currentAmount);
      return { goal, percentage, remainingAmount };
    });
  },

  buildMonthGridCells(year, month1Based) {
    const first = new Date(year, month1Based - 1, 1);
    // Monday=0 .. Sunday=6
    const shiftBack = (first.getDay() + 6) % 7;
    const daysInMonth = new Date(year, month1Based, 0).getDate();
    const totalCells = shiftBack + daysInMonth <= 35 ? 35 : 42;
    const cells = [];
    for (let i = 0; i < totalCells; i++) {
      const d = new Date(year, month1Based - 1, 1 - shiftBack + i);
      cells.push({
        dateKey: `${d.getFullYear()}-${DateFormatter.pad2(d.getMonth() + 1)}-${DateFormatter.pad2(d.getDate())}`,
        day: d.getDate(),
        inMonth: d.getMonth() === month1Based - 1,
        isSunday: d.getDay() === 0,
      });
    }
    return cells;
  },
};

export const PaydayCycle = {
  clampPaydayStartDay(day) {
    const n = Math.trunc(Number(day) || 1);
    return Math.min(28, Math.max(1, n));
  },

  calculateCycle(referenceMillis, paydayStartDay = 1, cycleOffset = 0) {
    const safeDay = this.clampPaydayStartDay(paydayStartDay);
    const ref = new Date(referenceMillis);
    let baseYear = ref.getFullYear();
    let baseMonthIdx = ref.getMonth();

    if (safeDay !== 1 && ref.getDate() >= safeDay) {
      baseMonthIdx += 1;
    }

    const anchor = new Date(baseYear, baseMonthIdx + cycleOffset, 1, 0, 0, 0, 0);
    const anchorYear = anchor.getFullYear();
    const anchorMonthIdx = anchor.getMonth();

    const startDate = safeDay === 1
      ? new Date(anchorYear, anchorMonthIdx, 1, 0, 0, 0, 0)
      : new Date(anchorYear, anchorMonthIdx - 1, safeDay, 0, 0, 0, 0);

    const endExclusiveDate = safeDay === 1
      ? new Date(anchorYear, anchorMonthIdx + 1, 1, 0, 0, 0, 0)
      : new Date(anchorYear, anchorMonthIdx, safeDay, 0, 0, 0, 0);

    const endInclusiveDate = new Date(
      endExclusiveDate.getFullYear(),
      endExclusiveDate.getMonth(),
      endExclusiveDate.getDate() - 1,
      0, 0, 0, 0
    );

    const monthKey = `${anchorYear}-${DateFormatter.pad2(anchorMonthIdx + 1)}`;

    let label;
    if (safeDay === 1) {
      label = `${FULL_MONTHS_ID[anchorMonthIdx]} ${anchorYear}`;
    } else if (startDate.getFullYear() === endInclusiveDate.getFullYear()) {
      label = `${startDate.getDate()} ${SHORT_MONTHS_ID[startDate.getMonth()]} - ${endInclusiveDate.getDate()} ${SHORT_MONTHS_ID[endInclusiveDate.getMonth()]} ${endInclusiveDate.getFullYear()}`;
    } else {
      label = `${startDate.getDate()} ${SHORT_MONTHS_ID[startDate.getMonth()]} ${startDate.getFullYear()} - ${endInclusiveDate.getDate()} ${SHORT_MONTHS_ID[endInclusiveDate.getMonth()]} ${endInclusiveDate.getFullYear()}`;
    }

    return {
      startMillis: startDate.getTime(),
      endExclusiveMillis: endExclusiveDate.getTime(),
      monthKey,
      label,
      startDateKey: DateFormatter.localDateKey(startDate.getTime()),
      endInclusiveDateKey: DateFormatter.localDateKey(endInclusiveDate.getTime()),
    };
  },
};

export const FinanceCalculator = {
  validateTransactionInput({ type, amount, walletId, targetWalletId, categoryId, categoryType, note }) {
    if (!Number.isSafeInteger(amount) || amount <= 0 || amount > MAX_AMOUNT) {
      return { valid: false, field: "amount", message: "Nominal harus lebih dari Rp 0" };
    }
    if (!walletId || !String(walletId).trim()) {
      return { valid: false, field: "wallet", message: "Pilih dompet terlebih dahulu" };
    }
    if (type === TransactionType.TRANSFER) {
      if (!targetWalletId || !String(targetWalletId).trim()) {
        return { valid: false, field: "targetWallet", message: "Pilih dompet tujuan transfer" };
      }
      if (targetWalletId === walletId) {
        return { valid: false, field: "targetWallet", message: "Dompet tujuan harus berbeda dari dompet asal" };
      }
    } else {
      if (!categoryId || !String(categoryId).trim()) {
        return { valid: false, field: "category", message: "Pilih kategori transaksi" };
      }
      if (categoryType && categoryType !== type) {
        return { valid: false, field: "category", message: "Kategori tidak cocok dengan tipe transaksi" };
      }
    }
    if ((note ?? "").length > 120) {
      return { valid: false, field: "note", message: "Catatan maksimal 120 karakter" };
    }
    return { valid: true };
  },

  computeWalletBalances(wallets, transactions) {
    const deltaByWallet = new Map();
    for (const tx of transactions) {
      if (tx.deletedAt != null) continue;
      if (tx.type === TransactionType.INCOME) {
        deltaByWallet.set(tx.walletId, (deltaByWallet.get(tx.walletId) ?? 0) + tx.amount);
      } else if (tx.type === TransactionType.EXPENSE) {
        deltaByWallet.set(tx.walletId, (deltaByWallet.get(tx.walletId) ?? 0) - tx.amount);
      } else if (tx.type === TransactionType.TRANSFER) {
        deltaByWallet.set(tx.walletId, (deltaByWallet.get(tx.walletId) ?? 0) - tx.amount);
        if (tx.targetWalletId) {
          deltaByWallet.set(tx.targetWalletId, (deltaByWallet.get(tx.targetWalletId) ?? 0) + tx.amount);
        }
      }
    }
    return wallets.map((wallet) => ({
      wallet,
      currentBalance: (wallet.initialBalance ?? 0) + (deltaByWallet.get(wallet.id) ?? 0),
    }));
  },

  computeCycleSummary(walletsWithBalance, transactions, cycle) {
    const totalBalance = walletsWithBalance
      .filter((item) => !item.wallet.isArchived)
      .reduce((sum, item) => sum + item.currentBalance, 0);

    let cycleIncome = 0;
    let cycleExpense = 0;
    for (const tx of transactions) {
      if (tx.deletedAt != null) continue;
      if (tx.occurredAt < cycle.startMillis || tx.occurredAt >= cycle.endExclusiveMillis) continue;
      if (tx.type === TransactionType.INCOME) cycleIncome += tx.amount;
      else if (tx.type === TransactionType.EXPENSE) cycleExpense += tx.amount;
    }

    return {
      totalBalance,
      cycleIncome,
      cycleExpense,
      netCashflow: cycleIncome - cycleExpense,
    };
  },

  computeExpenseBreakdown(transactions, categoriesById, cycle, maxPrimarySlices = 5) {
    const totals = new Map();
    let grandTotal = 0;

    for (const tx of transactions) {
      if (tx.deletedAt != null || tx.type !== TransactionType.EXPENSE) continue;
      if (tx.occurredAt < cycle.startMillis || tx.occurredAt >= cycle.endExclusiveMillis) continue;
      if (!tx.categoryId) continue;
      totals.set(tx.categoryId, (totals.get(tx.categoryId) ?? 0) + tx.amount);
      grandTotal += tx.amount;
    }

    if (grandTotal <= 0 || totals.size === 0) return [];

    const sorted = Array.from(totals.entries()).sort((a, b) => b[1] - a[1]);
    const topEntries = sorted.slice(0, maxPrimarySlices);
    const overflowEntries = sorted.slice(maxPrimarySlices);

    const result = topEntries.map(([catId, amount]) => {
      const cat = categoriesById.get(catId);
      const pct = Math.max(1, Math.round((amount / grandTotal) * 100));
      return {
        categoryId: catId,
        name: cat?.name ?? "Lainnya",
        iconKey: cat?.iconKey ?? "other",
        colorToken: cat?.colorToken ?? "slate",
        totalAmount: amount,
        percentage: pct,
      };
    });

    if (overflowEntries.length > 0) {
      const overflowSum = overflowEntries.reduce((acc, [, amt]) => acc + amt, 0);
      const pct = Math.max(1, Math.round((overflowSum / grandTotal) * 100));
      result.push({
        categoryId: "__overflow__",
        name: "Kategori Lainnya",
        iconKey: "other",
        colorToken: "slate",
        totalAmount: overflowSum,
        percentage: pct,
      });
    }

    return result;
  },

  computeBudgetProgress(budgets, categoriesById, transactions, cycle) {
    const activeBudgets = budgets.filter((b) => b.monthKey === cycle.monthKey);
    if (activeBudgets.length === 0) return [];

    const spentByCategory = new Map();
    for (const tx of transactions) {
      if (tx.deletedAt != null || tx.type !== TransactionType.EXPENSE) continue;
      if (tx.occurredAt < cycle.startMillis || tx.occurredAt >= cycle.endExclusiveMillis) continue;
      if (!tx.categoryId) continue;
      spentByCategory.set(tx.categoryId, (spentByCategory.get(tx.categoryId) ?? 0) + tx.amount);
    }

    return activeBudgets
      .map((budget) => {
        const category = categoriesById.get(budget.categoryId);
        if (!category) return null;
        const spent = spentByCategory.get(budget.categoryId) ?? 0;
        const pct = budget.limitAmount > 0 ? Math.round((spent / budget.limitAmount) * 100) : 0;
        const alertLevel =
          pct >= 100
            ? BudgetAlertLevel.EXCEEDED
            : pct >= 80
              ? BudgetAlertLevel.WARNING
              : BudgetAlertLevel.SAFE;
        return {
          budget,
          category,
          spentAmount: spent,
          remainingAmount: budget.limitAmount - spent,
          percentage: pct,
          alertLevel,
        };
      })
      .filter(Boolean)
      .sort((a, b) => b.percentage - a.percentage);
  },
};

export const BackupService = {
  encodeBackupJson({
    wallets,
    categories,
    transactions,
    budgets,
    quickPresets = [],
    schedules = [],
    savingsGoals = [],
    exportedAt = Date.now(),
  }) {
    const payload = {
      schemaVersion: 2,
      exportedAt,
      wallets: wallets.map((w) => ({
        id: w.id,
        name: w.name,
        type: w.type,
        initialBalance: w.initialBalance,
        colorToken: w.colorToken,
        iconKey: w.iconKey,
        isArchived: Boolean(w.isArchived),
        createdAt: w.createdAt,
        updatedAt: w.updatedAt,
      })),
      categories: categories.map((c) => ({
        id: c.id,
        name: c.name,
        type: c.type,
        iconKey: c.iconKey,
        colorToken: c.colorToken,
        sortOrder: c.sortOrder,
        isDefault: Boolean(c.isDefault),
      })),
      transactions: transactions.map((t) => ({
        id: t.id,
        type: t.type,
        amount: t.amount,
        walletId: t.walletId,
        targetWalletId: t.targetWalletId ?? null,
        categoryId: t.categoryId ?? null,
        note: t.note ?? "",
        occurredAt: t.occurredAt,
        createdAt: t.createdAt,
        updatedAt: t.updatedAt,
        deletedAt: t.deletedAt ?? null,
      })),
      budgets: budgets.map((b) => ({
        id: b.id,
        categoryId: b.categoryId,
        monthKey: b.monthKey,
        limitAmount: b.limitAmount,
        createdAt: b.createdAt,
        updatedAt: b.updatedAt,
      })),
      quickPresets: quickPresets.map((p) => ({
        id: p.id,
        title: p.title,
        type: p.type,
        amount: p.amount,
        categoryId: p.categoryId,
        walletId: p.walletId,
        note: p.note ?? "",
        sortOrder: p.sortOrder ?? 0,
      })),
      schedules: schedules.map((s) => ({
        id: s.id,
        title: s.title,
        category: s.category || ScheduleCategory.WORK,
        dateEpochDay: s.dateEpochDay ?? DateFormatter.dateKeyToEpochDay(s.dateKey),
        startMinute: s.startMinute ?? 540,
        endMinute: s.endMinute ?? 1020,
        location: s.location ?? "",
        note: s.note ?? "",
        amount: s.amount ?? null,
        reminderMinutesBefore: s.reminderMinutesBefore ?? 15,
        dynamicIslandEnabled: s.dynamicIslandEnabled !== false,
        status: s.status || ScheduleStatus.UPCOMING,
        completedAt: s.completedAt ?? null,
        createdAt: s.createdAt ?? exportedAt,
        updatedAt: s.updatedAt ?? exportedAt,
      })),
      savingsGoals: savingsGoals.map((g) => ({
        id: g.id,
        title: g.title,
        targetAmount: g.targetAmount,
        currentAmount: g.currentAmount ?? 0,
        iconKey: g.iconKey || "savings",
        colorToken: g.colorToken || "emerald",
        deadlineEpochDay: g.deadlineEpochDay ?? null,
        createdAt: g.createdAt ?? exportedAt,
        updatedAt: g.updatedAt ?? exportedAt,
      })),
    };
    return JSON.stringify(payload, null, 2);
  },

  parseAndValidateBackupJson(rawJson) {
    try {
      const byteLength = new TextEncoder().encode(rawJson).length;
      if (byteLength > MAX_JSON_BYTES) {
        return { ok: false, error: "Ukuran file backup terlalu besar (maks 10 MB)" };
      }

      const payload = JSON.parse(rawJson);
      if (!payload || typeof payload !== "object") {
        return { ok: false, error: "Format file JSON tidak valid" };
      }
      if (payload.schemaVersion !== 1 && payload.schemaVersion !== 2) {
        return { ok: false, error: `Versi skema backup tidak didukung: ${payload.schemaVersion}` };
      }
      if (!Array.isArray(payload.wallets) || payload.wallets.length === 0) {
        return { ok: false, error: "Backup tidak memiliki data dompet" };
      }
      if (!Array.isArray(payload.categories) || payload.categories.length === 0) {
        return { ok: false, error: "Backup tidak memiliki data kategori" };
      }

      const validWalletTypes = new Set(Object.values(WalletType));
      const validTxTypes = new Set(Object.values(TransactionType));

      const walletIds = new Set();
      const wallets = [];
      for (const w of payload.wallets) {
        if (!w || !String(w.id ?? "").trim() || !String(w.name ?? "").trim()) {
          return { ok: false, error: "Data dompet tidak valid" };
        }
        if (!validWalletTypes.has(w.type)) {
          return { ok: false, error: `Tipe dompet tidak valid: ${w.type}` };
        }
        if (!Number.isSafeInteger(w.initialBalance)) {
          return { ok: false, error: "Saldo awal dompet harus bilangan bulat" };
        }
        if (walletIds.has(w.id)) {
          return { ok: false, error: "Duplikasi ID dompet terdeteksi" };
        }
        walletIds.add(w.id);
        wallets.push({
          id: w.id,
          name: w.name,
          type: w.type,
          initialBalance: w.initialBalance,
          colorToken: w.colorToken || "emerald",
          iconKey: w.iconKey || "wallet",
          isArchived: Boolean(w.isArchived),
          createdAt: Number(w.createdAt) || Date.now(),
          updatedAt: Number(w.updatedAt) || Date.now(),
        });
      }

      const categoryIds = new Set();
      const categories = [];
      for (const c of payload.categories) {
        if (!c || !String(c.id ?? "").trim() || !String(c.name ?? "").trim()) {
          return { ok: false, error: "Data kategori tidak valid" };
        }
        if (c.type !== TransactionType.INCOME && c.type !== TransactionType.EXPENSE) {
          return { ok: false, error: "Tipe kategori tidak valid" };
        }
        if (categoryIds.has(c.id)) {
          return { ok: false, error: "Duplikasi ID kategori terdeteksi" };
        }
        categoryIds.add(c.id);
        categories.push({
          id: c.id,
          name: c.name,
          type: c.type,
          iconKey: c.iconKey || "other",
          colorToken: c.colorToken || "slate",
          sortOrder: Number.isFinite(c.sortOrder) ? c.sortOrder : 99,
          isDefault: Boolean(c.isDefault),
        });
      }

      const rawTransactions = Array.isArray(payload.transactions) ? payload.transactions : [];
      const transactions = [];
      for (const t of rawTransactions) {
        if (!t || !String(t.id ?? "").trim()) {
          return { ok: false, error: "ID transaksi kosong" };
        }
        if (!Number.isSafeInteger(t.amount) || t.amount <= 0) {
          return { ok: false, error: "Nominal transaksi harus lebih dari 0" };
        }
        if (!validTxTypes.has(t.type)) {
          return { ok: false, error: `Tipe transaksi tidak valid: ${t.type}` };
        }
        if (!walletIds.has(t.walletId)) {
          return { ok: false, error: "Referensi dompet tidak ditemukan pada transaksi" };
        }
        if (t.type === TransactionType.TRANSFER) {
          if (!t.targetWalletId || !walletIds.has(t.targetWalletId) || t.targetWalletId === t.walletId) {
            return { ok: false, error: "Dompet tujuan transfer tidak valid" };
          }
        } else if (!t.categoryId || !categoryIds.has(t.categoryId)) {
          return { ok: false, error: "Referensi kategori tidak ditemukan pada transaksi" };
        }
        transactions.push({
          id: t.id,
          type: t.type,
          amount: t.amount,
          walletId: t.walletId,
          targetWalletId: t.type === TransactionType.TRANSFER ? t.targetWalletId : null,
          categoryId: t.type === TransactionType.TRANSFER ? null : t.categoryId,
          note: String(t.note ?? "").slice(0, 120),
          occurredAt: Number(t.occurredAt) || Date.now(),
          createdAt: Number(t.createdAt) || Date.now(),
          updatedAt: Number(t.updatedAt) || Date.now(),
          deletedAt: t.deletedAt ?? null,
        });
      }

      const rawBudgets = Array.isArray(payload.budgets) ? payload.budgets : [];
      const budgets = [];
      for (const b of rawBudgets) {
        if (!b || !String(b.id ?? "").trim() || !Number.isSafeInteger(b.limitAmount) || b.limitAmount <= 0) {
          return { ok: false, error: "Data anggaran tidak valid" };
        }
        if (!categoryIds.has(b.categoryId)) {
          return { ok: false, error: "Referensi kategori anggaran tidak ditemukan" };
        }
        if (!/^\d{4}-\d{2}$/.test(String(b.monthKey ?? ""))) {
          return { ok: false, error: "Format bulan anggaran tidak valid" };
        }
        budgets.push({
          id: b.id,
          categoryId: b.categoryId,
          monthKey: b.monthKey,
          limitAmount: b.limitAmount,
          createdAt: Number(b.createdAt) || Date.now(),
          updatedAt: Number(b.updatedAt) || Date.now(),
        });
      }

      const rawPresets = Array.isArray(payload.quickPresets) ? payload.quickPresets : [];
      const quickPresets = [];
      for (const p of rawPresets) {
        if (!p || !String(p.id ?? "").trim() || !String(p.title ?? "").trim()) continue;
        if (!Number.isSafeInteger(p.amount) || p.amount <= 0) continue;
        if (!categoryIds.has(p.categoryId) || !walletIds.has(p.walletId)) continue;
        if (p.type !== TransactionType.EXPENSE && p.type !== TransactionType.INCOME) continue;
        quickPresets.push({
          id: p.id,
          title: p.title,
          type: p.type,
          amount: p.amount,
          categoryId: p.categoryId,
          walletId: p.walletId,
          note: String(p.note ?? "").slice(0, 120),
          sortOrder: Number.isFinite(p.sortOrder) ? p.sortOrder : 0,
        });
      }

      const validSchedCats = new Set(Object.values(ScheduleCategory));
      const validSchedStatuses = new Set(Object.values(ScheduleStatus));
      const rawSchedules = Array.isArray(payload.schedules) ? payload.schedules : [];
      const schedules = [];
      for (const s of rawSchedules) {
        if (!s || !String(s.id ?? "").trim() || !String(s.title ?? "").trim()) continue;
        const epochDay = Number.isFinite(s.dateEpochDay) ? s.dateEpochDay : DateFormatter.dateKeyToEpochDay(s.dateKey);
        schedules.push({
          id: s.id,
          title: String(s.title).slice(0, 64),
          category: validSchedCats.has(s.category) ? s.category : ScheduleCategory.WORK,
          dateEpochDay: epochDay,
          dateKey: s.dateKey || DateFormatter.epochDayToDateKey(epochDay),
          startMinute: Math.min(1439, Math.max(0, Number(s.startMinute) || 540)),
          endMinute: Math.min(1439, Math.max(0, Number(s.endMinute) || 1020)),
          location: String(s.location ?? "").slice(0, 60),
          note: String(s.note ?? "").slice(0, 140),
          amount: Number.isSafeInteger(s.amount) && s.amount > 0 ? s.amount : null,
          reminderMinutesBefore: Number.isFinite(s.reminderMinutesBefore) ? s.reminderMinutesBefore : 15,
          dynamicIslandEnabled: s.dynamicIslandEnabled !== false,
          status: validSchedStatuses.has(s.status) ? s.status : ScheduleStatus.UPCOMING,
          completedAt: s.completedAt ?? null,
          createdAt: Number(s.createdAt) || Date.now(),
          updatedAt: Number(s.updatedAt) || Date.now(),
        });
      }

      const rawGoals = Array.isArray(payload.savingsGoals) ? payload.savingsGoals : [];
      const savingsGoals = [];
      for (const g of rawGoals) {
        if (!g || !String(g.id ?? "").trim() || !String(g.title ?? "").trim()) continue;
        if (!Number.isSafeInteger(g.targetAmount) || g.targetAmount <= 0) continue;
        savingsGoals.push({
          id: g.id,
          title: String(g.title).slice(0, 40),
          targetAmount: g.targetAmount,
          currentAmount: Number.isSafeInteger(g.currentAmount) && g.currentAmount >= 0 ? g.currentAmount : 0,
          iconKey: g.iconKey || "savings",
          colorToken: g.colorToken || "emerald",
          deadlineEpochDay: g.deadlineEpochDay ?? null,
          createdAt: Number(g.createdAt) || Date.now(),
          updatedAt: Number(g.updatedAt) || Date.now(),
        });
      }

      return {
        ok: true,
        data: { wallets, categories, transactions, budgets, quickPresets, schedules, savingsGoals },
      };
    } catch (err) {
      return { ok: false, error: err?.message || "Gagal membaca file JSON backup" };
    }
  },

  escapeCsvCell(raw) {
    const cleaned = String(raw ?? "").replace(/\r\n/g, " ").replace(/\n/g, " ");
    const safe =
      cleaned.length > 0 && ["=", "+", "-", "@"].includes(cleaned[0])
        ? `'${cleaned}`
        : cleaned;
    if (safe.includes(",") || safe.includes('"')) {
      return `"${safe.replace(/"/g, '""')}"`;
    }
    return safe;
  },

  exportTransactionsCsv(transactions, walletsById, categoriesById) {
    const lines = ["Tanggal,Tipe,Nominal,Dompet,Dompet Tujuan,Kategori,Catatan"];
    const sorted = transactions
      .filter((tx) => tx.deletedAt == null)
      .slice()
      .sort((a, b) => b.occurredAt - a.occurredAt);

    for (const tx of sorted) {
      const dateText = DateFormatter.formatCsvDateTime(tx.occurredAt);
      const walletName = walletsById.get(tx.walletId)?.name ?? "-";
      const targetName = tx.targetWalletId ? (walletsById.get(tx.targetWalletId)?.name ?? "-") : "-";
      const categoryName =
        tx.type === TransactionType.TRANSFER
          ? "Transfer"
          : (tx.categoryId ? (categoriesById.get(tx.categoryId)?.name ?? "Lainnya") : "Lainnya");
      const cells = [
        dateText,
        tx.type,
        String(tx.amount),
        walletName,
        targetName,
        categoryName,
        tx.note ?? "",
      ].map((c) => this.escapeCsvCell(c));
      lines.push(cells.join(","));
    }
    return lines.join("\n") + "\n";
  },
};

export function createId(prefix = "id") {
  if (typeof globalThis.crypto?.randomUUID === "function") {
    return globalThis.crypto.randomUUID();
  }
  return `${prefix}_${Date.now()}_${Math.random().toString(36).slice(2, 10)}`;
}

export async function hashPin(pin) {
  const salted = `sakuku-local-pin-v1:${pin}`;
  if (globalThis.crypto?.subtle) {
    const buf = await globalThis.crypto.subtle.digest("SHA-256", new TextEncoder().encode(salted));
    return Array.from(new Uint8Array(buf))
      .map((b) => b.toString(16).padStart(2, "0"))
      .join("");
  }
  let h1 = 0x811c9dc5;
  let h2 = 0x9e3779b9;
  for (let i = 0; i < salted.length; i++) {
    const c = salted.charCodeAt(i);
    h1 = Math.imul(h1 ^ c, 0x01000193);
    h2 = Math.imul(h2 ^ (c + i), 0x85ebca6b);
  }
  return `${(h1 >>> 0).toString(16).padStart(8, "0")}${(h2 >>> 0).toString(16).padStart(8, "0")}`;
}
