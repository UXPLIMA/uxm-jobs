package com.uxplima.jobs.application.message;

import com.uxplima.uxmlib.text.message.MessageKey;

public enum Keys implements MessageKey {
    CONTENT_CONTRACT_EVENING_SHIFT_DONE("contract.evening-shift.done", "<tag:'JOBS'> <body>The promotion is yours."),
    CONTENT_CONTRACT_EVENING_SHIFT_LATE(
            "contract.evening-shift.late",
            "<tag:'JOBS'> <body>The deadline passed. The contract runs on without the goal."),
    CONTENT_CONTRACT_WEEKEND_CREW_DONE(
            "contract.weekend-crew.done",
            "<tag:'JOBS'> <body><value><plain>%player%</plain><body> finished the weekend crew contract."),
    CONTENT_CONTRACT_WEEKEND_CREW_LATE(
            "contract.weekend-crew.late", "<tag:'JOBS'> <body>The weekend passed and the goal did not."),
    CONTENT_REWARD_BUILDER_10("reward.builder.10", "<tag:'JOBS'> <body>Level 10. The good stone is worth laying now."),
    CONTENT_REWARD_BUILDER_25("reward.builder.25", "<tag:'JOBS'> <body>Level 25. The fine blocks pay."),
    CONTENT_REWARD_BUILDER_MASTERED(
            "reward.builder.mastered",
            "<tag:'JOBS'> <body><value><plain>%player%</plain><body> has mastered the Builder job."),
    CONTENT_REWARD_ENCHANTER_10("reward.enchanter.10", "<tag:'JOBS'> <body>Level 10. The librarian talks to you now."),
    CONTENT_REWARD_ENCHANTER_25("reward.enchanter.25", "<tag:'JOBS'> <body>Level 25. The rare enchantments pay."),
    CONTENT_REWARD_ENCHANTER_MASTERED(
            "reward.enchanter.mastered",
            "<tag:'JOBS'> <body><value><plain>%player%</plain><body> has mastered the Enchanter job."),
    CONTENT_REWARD_FARMER_10("reward.farmer.10", "<tag:'JOBS'> <body>Level 10. The field is yours."),
    CONTENT_REWARD_FARMER_25("reward.farmer.25", "<tag:'JOBS'> <body>Level 25. The wart beds pay now."),
    CONTENT_REWARD_FARMER_MASTERED(
            "reward.farmer.mastered",
            "<tag:'JOBS'> <body><value><plain>%player%</plain><body> has mastered the Farmer job."),
    CONTENT_REWARD_FISHERMAN_10("reward.fisherman.10", "<tag:'JOBS'> <body>Level 10. The water pays you now."),
    CONTENT_REWARD_FISHERMAN_30("reward.fisherman.30", "<tag:'JOBS'> <body>Level 30. The rare buckets pay."),
    CONTENT_REWARD_FISHERMAN_MASTERED(
            "reward.fisherman.mastered",
            "<tag:'JOBS'> <body><value><plain>%player%</plain><body> has mastered the Fisherman job."),
    CONTENT_REWARD_HUNTER_10("reward.hunter.10", "<tag:'JOBS'> <body>Level 10. The night pays now."),
    CONTENT_REWARD_HUNTER_20("reward.hunter.20", "<tag:'JOBS'> <body>Level 20. Bounties are open to you."),
    CONTENT_REWARD_HUNTER_MASTERED(
            "reward.hunter.mastered",
            "<tag:'JOBS'> <body><value><plain>%player%</plain><body> has mastered the Hunter job."),
    CONTENT_REWARD_MINER_10("reward.miner.10", "<tag:'JOBS'> <body>Level 10. You are a real miner now."),
    CONTENT_REWARD_MINER_25("reward.miner.25", "<tag:'JOBS'> <body>Level 25. The deep seams are yours."),
    CONTENT_REWARD_MINER_50("reward.miner.50", "<tag:'JOBS'> <body>Level 50. Take the pick."),
    CONTENT_REWARD_MINER_75(
            "reward.miner.75", "<tag:'JOBS'> <body><value><plain>%player%</plain><body> reached level 75 as a Miner."),
    CONTENT_REWARD_MINER_MASTER_TITLE("reward.miner.master-title", "<value>Master Miner"),
    CONTENT_REWARD_MINER_MASTERED(
            "reward.miner.mastered",
            "<tag:'JOBS'> <body><value><plain>%player%</plain><body> has mastered the Miner job."),
    CONTENT_REWARD_SMITH_10("reward.smith.10", "<tag:'JOBS'> <body>Level 10. The furnace pays properly now."),
    CONTENT_REWARD_SMITH_25("reward.smith.25", "<tag:'JOBS'> <body>Level 25. The good tools are worth repairing."),
    CONTENT_REWARD_SMITH_MASTERED(
            "reward.smith.mastered",
            "<tag:'JOBS'> <body><value><plain>%player%</plain><body> has mastered the Smith job."),
    CONTENT_REWARD_WAGE("reward.wage", "<tag:'JOBS'> <body>Level 50. Take the wage."),
    CONTENT_REWARD_WOODCUTTER_10("reward.woodcutter.10", "<tag:'JOBS'> <body>Level 10. The forest knows you."),
    CONTENT_REWARD_WOODCUTTER_25("reward.woodcutter.25", "<tag:'JOBS'> <body>Level 25. The nether stems pay now."),
    CONTENT_REWARD_WOODCUTTER_MASTERED(
            "reward.woodcutter.mastered",
            "<tag:'JOBS'> <body><value><plain>%player%</plain><body> has mastered the Woodcutter job."),
    CONTENT_SHOP_DONE_ARROW("shop.done.arrow", "<tag:'JOBS'> <body>One arrow is enough now."),
    CONTENT_SHOP_DONE_BONE_MEAL("shop.done.bone-meal", "<tag:'JOBS'> <body>It grows nothing this plugin pays for."),
    CONTENT_SHOP_DONE_BUILD("shop.done.build", "<tag:'JOBS'> <body>Build something worth the wage."),
    CONTENT_SHOP_DONE_EVERY_LADDER(
            "shop.done.every-ladder",
            "<tag:'JOBS'> <body><value><plain>%player_name%</plain><body> has climbed every ladder this server has."),
    CONTENT_SHOP_DONE_FOUR("shop.done.four", "<tag:'JOBS'> <body>Four of these and no more."),
    CONTENT_SHOP_DONE_MENDING(
            "shop.done.mending",
            "<tag:'JOBS'> <body><value><plain>%player_name%</plain><body> bought a mending book from the job shop."),
    CONTENT_SHOP_DONE_PICKAXE("shop.done.pickaxe", "<tag:'JOBS'> <body>The pickaxe is yours."),
    CONTENT_SHOP_DONE_SAPLINGS("shop.done.saplings", "<tag:'JOBS'> <body>Plant them where you cut."),
    CONTENT_SHOP_DONE_WATER("shop.done.water", "<tag:'JOBS'> <body>The water will be kinder."),
    USAGE("admin.usage", "<tag:'JOBS'> <body>Add <value>help<body> after this command to see everything it does."),
    VERSION("admin.version", "<tag:'JOBS'> <body>uxmJobs <value><version>"),
    DOCTOR_HEADER("admin.doctor.header", "<h:'How this plugin is'>"),
    DOCTOR_OK("admin.doctor.ok", "<good>ok<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_WARN("admin.doctor.warn", "<warn>warn<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_FAIL("admin.doctor.fail", "<bad>fail<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_WELL("admin.doctor.well", "<tag:'JOBS'> <body>Everything answered."),
    DOCTOR_UNWELL(
            "admin.doctor.unwell",
            "<etag:'ERROR'> <body>Something is wrong above. The console carries the whole of it."),
    DOCTOR_CHECK_STORAGE("admin.doctor.check.storage", "storage"),
    DOCTOR_CHECK_JOBS("admin.doctor.check.jobs", "jobs"),
    DOCTOR_CHECK_CURRENCIES("admin.doctor.check.currencies", "currencies"),
    DOCTOR_CHECK_ZONES("admin.doctor.check.zones", "zones"),
    DOCTOR_CHECK_WINDOWS("admin.doctor.check.windows", "menus"),
    DOCTOR_CHECK_PLACEHOLDERS("admin.doctor.check.placeholders", "placeholders"),
    DOCTOR_CURRENCIES_NONE(
            "admin.doctor.currencies.none", "no economy plugin answered, so jobs that pay money pay nothing"),
    DOCTOR_CURRENCIES_NONE_MISSING(
            "admin.doctor.currencies.none-missing",
            "no economy plugin answered, so jobs that pay money pay nothing; not on this server: <missing>"),
    DOCTOR_CURRENCIES_FOUND("admin.doctor.currencies.found", "<found>"),
    DOCTOR_CURRENCIES_FOUND_MISSING("admin.doctor.currencies.found-missing", "<found>; not on this server: <missing>"),
    DOCTOR_STORAGE_ANSWERED("admin.doctor.storage.answered", "the database answered: <where>"),
    DOCTOR_STORAGE_SILENT(
            "admin.doctor.storage.silent", "the storage did not answer, so nobody can join a job or be paid"),
    DOCTOR_JOBS_NONE("admin.doctor.jobs.none", "no job was read, so there is nothing to join"),
    DOCTOR_JOBS_READ("admin.doctor.jobs.read", "<found> read"),
    DOCTOR_ZONES_OFF("admin.doctor.zones.off", "turned off, so work pays the same everywhere"),
    DOCTOR_ZONES_NONE("admin.doctor.zones.none", "turned on, but no zone exists, so work pays the same everywhere"),
    DOCTOR_ZONES_DRAWN("admin.doctor.zones.drawn", "<found> zones"),
    DOCTOR_WINDOWS_NONE("admin.doctor.windows.none", "no menu file was read, so no menu can open"),
    DOCTOR_WINDOWS_READ("admin.doctor.windows.read", "<count> read"),
    DOCTOR_PLACEHOLDERS_PUBLISHED("admin.doctor.placeholders.published", "published"),
    DOCTOR_PLACEHOLDERS_ABSENT(
            "admin.doctor.placeholders.absent",
            "PlaceholderAPI is not on this server, so our placeholders show nothing; the rest works"),
    RELOADED("admin.reloaded", "<tag:'JOBS'> <body>The configuration is loaded again, in <value><ms><body> ms."),
    RELOAD_FAILED("admin.reload-failed", "<etag:'ERROR'> <body>The reload failed. The console holds the reason."),

    JOB_JOINED("job.joined", "<tag:'JOBS'> <body>You are now a <value><job><body>."),
    JOB_JOINED_RESTORED(
            "job.joined-restored",
            "<tag:'JOBS'> <body>You are a <value><job><body> again, at level <value><level_number><body>. The archive kept <value><experience><body> experience."),
    JOB_UNKNOWN("job.unknown", "<etag:'ERROR'> <body>No job is called <value><input><body>."),
    JOB_ALREADY_HELD("job.already-held", "<etag:'ERROR'> <body>You already work as a <value><job><body>."),
    JOB_NOT_HELD("job.not-held", "<etag:'ERROR'> <body>You do not work as a <value><job><body>."),
    JOB_UNREADABLE("job.unreadable", "<etag:'ERROR'> <body>Your jobs could not be read. Join again in a moment."),
    JOB_NO_SLOT(
            "job.no-slot",
            "<etag:'ERROR'> <body>You hold <value><limit><body> jobs already. Leave one before you take another."),
    JOB_NO_SEATS(
            "job.no-seats",
            "<etag:'ERROR'> <body>Every one of the <value><seats><body> places in <value><job><body> is taken."),
    JOB_COOLING_DOWN(
            "job.cooling-down",
            "<etag:'ERROR'> <body>You left <value><job><body> too recently. Wait <value><time><body>."),
    JOB_NOT_QUALIFIED("job.not-qualified", "<etag:'ERROR'> <body>You do not meet what <value><job><body> asks for."),
    JOB_JOIN_FEE_UNPAID(
            "job.join-fee-unpaid",
            "<etag:'ERROR'> <body>Joining <value><job><body> costs <value><cost><body> and you cannot pay it."),
    JOB_LEFT(
            "job.left",
            "<tag:'JOBS'> <body>You left <value><job><body>. It cost <value><cost><body>, and the archive kept <value><experience><body> experience."),
    JOB_LEAVE_UNPAID(
            "job.leave-unpaid",
            "<etag:'ERROR'> <body>Leaving <value><job><body> costs <value><cost><body> and you cannot pay it."),
    JOB_LEAVE_CONFIRM(
            "job.leave-confirm",
            "<tag:'JOBS'> <body>Leaving <value><job><body> costs <value><cost><body>. The archive keeps <value><experience><body> experience and gives part of it back if you return."),

    REWARD_CLAIMED(
            "job.reward-claimed",
            "<tag:'JOBS'> <body>You took the level <value><level_number><body> reward of <value><job><body>."),
    REWARD_NOT_REACHED(
            "job.reward-not-reached",
            "<etag:'ERROR'> <body>This reward is for level <value><level_number><body>. Reach it first."),

    JOB_LEVEL_UP(
            "job.level-up", "<tag:'JOBS'> <body>You are now a level <value><level_number><body> <value><job><body>."),
    JOB_LEVEL_UP_BROADCAST(
            "job.level-up-broadcast",
            "<tag:'JOBS'> <body><value><player><body> reached level <value><level_number><body> as a <value><job><body>."),

    JOB_LIST_HEADER("job.list-header", "<h:'Jobs'>"),
    JOB_LIST_LINE(
            "job.list-line",
            "<value><job><body> <dim>level <value><level_number><body> <dim>(<value><progress><dim>%)"),
    JOB_LIST_EMPTY("job.list-empty", "<tag:'JOBS'> <body>You work no job yet. Open the menu to pick one."),
    JOB_BROWSE_LINE("job.browse-line", "<value><job><body> <dim>: <subtext><description>"),
    JOB_STATS(
            "job.stats",
            "<tag:'JOBS'> <body><value><job><body> level <value><level_number><body>, <value><experience><body> experience, <value><remaining><body> to the next."),
    JOB_POINTS("job.points", "<tag:'JOBS'> <body>You hold <value><points><body> job points."),

    TOP_HEADER("top.header", "<h:'Top'> <subtext><job>"),
    TOP_LINE("top.line", "<dim><rank_place>. <value><player><body> <dim>level <value><level_number>"),
    TOP_EMPTY("top.empty", "<tag:'JOBS'> <body>Nobody has worked this job yet."),
    TOP_NOT_READY("top.not-ready", "<tag:'JOBS'> <body>The board is being worked out. Try again in a moment."),
    TOP_UNKNOWN("top.unknown", "<etag:'ERROR'> <body>There is no board <value><board> <period><body>."),
    TOP_PERIOD_HEADER("top.period-header", "<h:'Top'> <subtext><board>, <period>"),
    TOP_PERIOD_LINE("top.period-line", "<dim><rank_place>. <value><player><body> <dim>- <value><score>"),
    BOARD_TOTAL("board.total", "every job"),
    PERIOD_ALLTIME("period.alltime", "all time"),
    PERIOD_MONTHLY("period.monthly", "this month"),
    PERIOD_WEEKLY("period.weekly", "this week"),
    PERIOD_DAILY("period.daily", "today"),
    PLACEHOLDER_NOBODY("placeholder.nobody", "Nobody"),
    PLACEHOLDER_NONE("placeholder.none", "-"),
    PLACEHOLDER_RESETS_DAYS("placeholder.resets.days", "<days>d <hours>h"),
    PLACEHOLDER_RESETS_HOURS("placeholder.resets.hours", "<hours>h <minutes>m"),
    PLACEHOLDER_RESETS_MINUTES("placeholder.resets.minutes", "<minutes>m"),

    PAY_ACTION_BAR("pay.action-bar", "<value><money_amount> <dim>| <value><experience> <dim>xp <dim>| <value><job>"),
    PAY_TOGGLED_ON("pay.toggled-on", "<tag:'JOBS'> <body>You will see what each piece of work paid."),
    PAY_TOGGLED_OFF("pay.toggled-off", "<tag:'JOBS'> <body>You will not see what each piece of work paid."),
    BOSS_BAR_TOGGLED_ON("pay.boss-bar-on", "<tag:'JOBS'> <body>The progress bar is on."),
    BOSS_BAR_TOGGLED_OFF("pay.boss-bar-off", "<tag:'JOBS'> <body>The progress bar is off."),
    BOSS_BAR_PROGRESS("pay.boss-bar", "<value><job> <dim>level <value><level_number> <dim>(<value><progress><dim>%)"),
    SERVER_ACCOUNT_EMPTY(
            "pay.server-account-empty",
            "<etag:'ERROR'> <body>The account this server pays wages from is empty. Tell your staff."),

    WHY_HEADER("why.header", "<h:'Why'> <subtext><caps><action></caps>"),
    WHY_NOTHING("why.nothing", "<tag:'JOBS'> <body>Nothing has paid you yet."),
    WORD_VERDICT_PAY("words.verdict.pay", "paid"),
    WORD_VERDICT_PLACED_BY_PLAYER("words.verdict.placed-by-player", "a player placed this block"),
    WORD_VERDICT_ALREADY_PAID_HERE("words.verdict.already-paid-here", "already paid here"),
    WORD_REASON_NONE("words.reason.none", "nothing"),
    WORD_REASON_CREATIVE("words.reason.creative", "creative mode"),
    WORD_REASON_DISABLED_WORLD("words.reason.disabled-world", "a world with jobs off"),
    WORD_REASON_FORBIDDEN_VEHICLE("words.reason.forbidden-vehicle", "a forbidden vehicle"),
    WORD_REASON_FERTILISED("words.reason.fertilised", "fertilised"),
    WORD_REASON_GENERATOR_BLOCK("words.reason.generator-block", "a generator block"),
    WORD_REASON_DAMAGE_SHARE("words.reason.damage-share", "too small a share of the damage"),
    WORD_REASON_SPAWNER("words.reason.spawner", "from a spawner"),
    WORD_REASON_ARTIFICIAL_SPAWN("words.reason.artificial-spawn", "placed, not born"),
    WORD_REASON_HOPPER_FED("words.reason.hopper-fed", "fed by a hopper"),
    WORD_REASON_HAND_FED("words.reason.hand-fed", "fed by hand"),
    WORD_STEP_BASE("words.step.base", "base wage"),
    WORD_STEP_DECAY("words.step.decay", "decay"),
    WORD_STEP_BOOSTER("words.step.booster", "boosters"),
    WORD_STEP_ZONE("words.step.zone", "zone"),
    WORD_STEP_CLAIM("words.step.claim", "claim"),
    WORD_STEP_BOUNDED("words.step.bounded", "after the bounds"),
    WORD_STEP_CAP("words.step.cap", "income cap"),
    WORD_STEP_TAX("words.step.tax", "tax"),
    WHY_LINE("why.line", "<dim><caps><step></caps> <dim>: <value><caps><detail></caps>"),
    WHY_LEDGER("why.ledger", "<dim>placed block ledger <dim>: <value><caps><verdict></caps>"),
    WHY_GRADE(
            "why.grade",
            "<dim>protection <dim>: <value><caps><reason></caps> <dim>(<value><caps><multiplier></caps><dim>)"),
    WHY_RESULT("why.result", "<tag:'JOBS'> <body>It paid <value><amount><body>."),

    BOOSTER_NONE("booster.none", "<tag:'JOBS'> <body>Nothing is boosting you right now."),
    BOOSTER_LINE(
            "booster.line",
            "<value><caps><multiplier></caps><dim>x <body><caps><kind></caps> <dim><caps><detail></caps>"),
    BOOSTER_STARTED(
            "booster.started",
            "<tag:'JOBS'> <body>A <value><caps><multiplier></caps><body> times boost is running for <value><time><body>."),
    BOOSTER_STOPPED("booster.stopped", "<tag:'JOBS'> <body>The boost is over."),
    BOOSTER_BROADCAST(
            "booster.broadcast",
            "<tag:'JOBS'> <body>A <value><caps><multiplier></caps><body> times job boost is running for <value><time><body>."),

    PREVIEW_HEADER("preview.header", "<h:'Preview'> <subtext><job>"),
    PREVIEW_LINE(
            "preview.line",
            "<value><action><body> <dim>: <value><level1> <dim>/ <value><level10> <dim>/ <value><level50> <dim>/ <value><level100>"),
    PREVIEW_CLAMPED(
            "preview.clamped", "<etag:'BOUND'> <body><action> is held by its bound at level <value><level_number>."),

    REPORT_HEADER("report.header", "<h:'Report'> <subtext><window>"),
    REPORT_LINE("report.line", "<value><job><body> <dim>: <value><amount><dim> over <value><payments><dim> payments"),
    REPORT_EMPTY("report.empty", "<tag:'JOBS'> <body>Nothing has been paid in this window."),
    ALERT_LINE(
            "report.alert",
            "<etag:'ALERT'> <body><value><player><body> earned <value><amount><body> as a <value><job><body>, <value><multiple><body> times the median. This is a heuristic and it is sometimes wrong."),

    ADMIN_EXPERIENCE_GIVEN(
            "admin.experience-given",
            "<tag:'JOBS'> <body><value><player><body> now holds <value><experience><body> experience in <value><job><body>."),
    ADMIN_LEVEL_SET(
            "admin.level-set",
            "<tag:'JOBS'> <body><value><player><body> is level <value><level_number><body> in <value><job><body>."),
    ADMIN_POINTS_GIVEN(
            "admin.points-given", "<tag:'JOBS'> <body><value><player><body> now holds <value><points><body> points."),
    ADMIN_PRUNED(
            "admin.pruned",
            "<tag:'JOBS'> <body>The prune dropped <value><ledger><body> ledger rows, <value><decay><body> decay counters and <value><payout><body> payout rows."),
    ADMIN_PLAYER_RESET(
            "admin.player-reset",
            "<tag:'JOBS'> <body><value><player><body> holds no job and no points now, and is off every board."),
    ADMIN_UNKNOWN_PLAYER("admin.unknown-player", "<etag:'ERROR'> <body>No player called <value><input><body>."),
    ADMIN_INSPECT_BLOCK("admin.inspect-block", "<tag:'JOBS'> <body>That block is <value><id><body>."),
    ADMIN_INSPECT_ITEM("admin.inspect-item", "<tag:'JOBS'> <body>That item is <value><id><body>."),
    ADMIN_INSPECT_ENTITY("admin.inspect-entity", "<tag:'JOBS'> <body>That creature is <value><id><body>."),
    ADMIN_INSPECT_NOTHING("admin.inspect-nothing", "<etag:'ERROR'> <body>Look at something first."),

    CONTRACT_SIGNED(
            "contract.signed",
            "<tag:'JOBS'> <body>You signed <value><contract><body>. It cost <value><cost><body> and it runs for <value><hours><body> hours."),
    CONTRACT_UNKNOWN("contract.unknown", "<etag:'ERROR'> <body>No contract is called <value><input><body>."),
    CONTRACT_ALREADY_SIGNED(
            "contract.already-signed", "<etag:'ERROR'> <body>You have already signed <value><contract><body>."),
    CONTRACT_WRONG_JOB(
            "contract.wrong-job",
            "<etag:'ERROR'> <body><value><contract><body> is written for the <value><job><body>, and you do not work it."),
    CONTRACT_NO_SLOTS(
            "contract.no-slots",
            "<etag:'ERROR'> <body>Every one of the <value><slots><body> places on <value><contract><body> is taken."),
    CONTRACT_NOT_QUALIFIED(
            "contract.not-qualified", "<etag:'ERROR'> <body>You do not meet what <value><contract><body> asks for."),
    CONTRACT_CANNOT_AFFORD(
            "contract.cannot-afford",
            "<etag:'ERROR'> <body>Signing <value><contract><body> costs <value><cost><body> and you cannot pay it."),
    CONTRACT_CANCELLED(
            "contract.cancelled",
            "<tag:'JOBS'> <body>You cancelled <value><contract><body>. What you paid to sign it stays spent."),
    CONTRACT_NOT_SIGNED("contract.not-signed", "<etag:'ERROR'> <body>You have not signed <value><input><body>."),
    CONTRACT_COOLING_DOWN(
            "contract.cooling-down",
            "<etag:'ERROR'> <body>You signed <value><contract><body> too recently. Wait <value><time><body> minutes."),
    CONTRACT_LIST_HEADER("contract.list-header", "<h:'Contracts'>"),
    CONTRACT_LIST_EMPTY("contract.list-empty", "<tag:'JOBS'> <body>You have signed no contract."),
    CONTRACT_NONE_OFFERED("contract.none-offered", "<tag:'JOBS'> <body>This server offers no contract."),
    CONTRACT_LINE("contract.line", "<value><contract><body> <dim>for the <value><job><dim>, costs <value><cost>"),
    CONTRACT_HELD_LINE(
            "contract.held-line",
            "<value><contract><body> <dim>: <value><points><dim> points of <value><goal><dim>, <value><hours><dim> hours left"),
    CONTRACT_IN_SHIFT(
            "contract.in-shift", "<tag:'JOBS'> <body>You are inside the working hours of <value><contract><body>."),
    CONTRACT_OUT_OF_SHIFT(
            "contract.out-of-shift",
            "<tag:'JOBS'> <body>You are outside the working hours of <value><contract><body>."),

    SHOP_BOUGHT(
            "shop.bought",
            "<tag:'JOBS'> <body>You bought <value><entry><body> for <value><cost><body> points. You hold <value><points><body>."),
    SHOP_UNKNOWN_ENTRY("shop.unknown-entry", "<etag:'ERROR'> <body>The shop has no <value><input><body>."),
    SHOP_NOT_REACHED("shop.not-reached", "<etag:'ERROR'> <body>You have not reached <value><entry><body> yet."),
    SHOP_NOT_ENOUGH_POINTS(
            "shop.not-enough-points",
            "<etag:'ERROR'> <body><value><entry><body> costs <value><cost><body> points and you hold <value><points><body>."),
    SHOP_EMPTY("shop.empty", "<tag:'JOBS'> <body>There is nothing in the shop you have reached yet."),
    SHOP_LINE("shop.line", "<value><entry><body> <dim>: <value><cost><dim> points"),
    MENU_TITLE_SHOP("menu.title.shop", "<value>Job shop"),

    MENU_MISSING(
            "menu.missing",
            "<etag:'ERROR'> <body>The window <value><menu><body> has no file. Ask your staff to put it back."),
    MENU_TITLE_JOBS("menu.title.jobs", "<value>Jobs"),
    MENU_TITLE_JOB("menu.title.job", "<value><job_name>"),
    MENU_TITLE_LEVELS("menu.title.levels", "<value><job_name> <dim>levels"),
    MENU_TITLE_QUIT("menu.title.quit", "<value>Leave <job_name>?"),
    MENU_TITLE_TOP("menu.title.top", "<value>Top"),
    MENU_TITLE_BOOSTERS("menu.title.boosters", "<value>Boosters"),
    MENU_TITLE_CONTRACTS("menu.title.contracts", "<value>Contracts"),
    MENU_TITLE_CONTRACT("menu.title.contract", "<value><contract_name>"),
    MENU_TITLE_REPORT("menu.title.report", "<value>Payout report"),
    MENU_TITLE_EDITOR("menu.title.editor", "<value>Job editor"),
    MENU_BUTTON_PREVIOUS("menu.button.previous", "<accent>← Previous page"),
    MENU_BUTTON_NEXT("menu.button.next", "<accent>→ Next page"),
    MENU_BUTTON_BACK("menu.button.back", "<accent>« Back"),

    EDITOR_BAD_ID(
            "editor.bad-id",
            "<etag:'ERROR'> <body><value><input><body> will not do as an id."
                    + " Use lower case letters, digits, a dash or an underscore."),
    EDITOR_CREATED("editor.created", "<tag:'JOBS'> <body><value><name><body> is written. Open it and fill it in."),
    EDITOR_EXISTS("editor.exists", "<etag:'ERROR'> <body>A file already carries the id <value><name><body>."),
    EDITOR_DELETED("editor.deleted", "<tag:'JOBS'> <body><value><name><body> is gone."),
    EDITOR_OFF(
            "editor.off",
            "<etag:'ERROR'> <body>The in-game editor is off on this server."
                    + " Turn it on with <value>editor.enabled<body> in config.conf."),
    EDITOR_UNKNOWN("editor.unknown", "<etag:'ERROR'> <body>No job is called <value><name><body>."),
    MENU_EDITOR_CRUMB("menu.editor.crumb", "Job"),
    MENU_EDITOR_JOB_CRUMB("menu.editor.job-crumb", "Editing"),
    MENU_EDITOR_DESCRIPTION("menu.editor.description", "Every line of the file, on a button."),
    MENU_EDITOR_VALUE("menu.editor.value", "<value>"),
    MENU_EDITOR_ACTION("menu.editor.action", "Click to change"),
    MENU_EDITOR_ACTION_EDIT("menu.editor.action-edit", "Click to edit"),
    MENU_EDITOR_PICK("menu.editor.pick", "Click to pick the next one"),
    MENU_EDITOR_NEW("menu.editor.new", "Type the id of the new job"),
    MENU_EDITOR_DELETE("menu.editor.delete", "Delete this job"),
    MENU_EDITOR_DELETE_CONFIRM("menu.editor.delete-confirm", "Click again to delete it"),
    MENU_EDITOR_ID_LABEL("menu.editor.id-label", "Id"),
    MENU_EDITOR_LEVELS_LABEL("menu.editor.levels-label", "Levels"),
    MENU_EDITOR_ROWS_LABEL("menu.editor.rows-label", "Priced rows"),
    MENU_EDITOR_NAME("menu.editor.name", "The name a player reads"),
    MENU_EDITOR_DESCRIPTION_LINE("menu.editor.description-line", "What the job is for, in one sentence"),
    MENU_EDITOR_ICON("menu.editor.icon", "The material the menus draw it with"),
    MENU_EDITOR_CURVE_SHAPE("menu.editor.curve-shape", "How a level's cost is worked out"),
    MENU_EDITOR_CURVE_BASE("menu.editor.curve-base", "What the first level costs"),
    MENU_EDITOR_CURVE_FACTOR("menu.editor.curve-factor", "What each level multiplies the last by, in hundredths"),
    MENU_EDITOR_MAX_LEVEL("menu.editor.max-level", "The highest level in the curve"),
    MENU_EDITOR_LEVEL_CAP("menu.editor.level-cap", "The top a player reaches with no node"),
    MENU_EDITOR_LEVEL_CAP_NODE("menu.editor.level-cap-node", "The node that raises the top"),
    MENU_EDITOR_SEATS("menu.editor.seats", "How many players may hold it at once, zero for no limit"),
    MENU_EDITOR_PAID_IN("menu.editor.paid-in", "What joining and leaving are paid in"),
    MENU_EDITOR_JOIN_COST("menu.editor.join-cost", "What joining costs"),
    MENU_EDITOR_LEAVE_COST("menu.editor.leave-cost", "What leaving costs"),
    MENU_EDITOR_REQUIREMENTS("menu.editor.requirements", "What a player must pass before they may join"),
    MENU_EDITOR_LIST_TITLE("menu.editor.list.title", "Lines"),
    MENU_EDITOR_LIST_ENTRY("menu.editor.list.entry", "<value><line>"),
    MENU_EDITOR_LIST_HINTS("menu.editor.list.hints", "<subtext>Left click to change it, right click to remove it."),
    MENU_EDITOR_LIST_ADD("menu.editor.list.add", "<accent>Add a line"),
    MENU_EDITOR_LIST_ADD_PROMPT("menu.editor.list.add-prompt", "Type the line to add"),
    MENU_EDITOR_LIST_EDIT_PROMPT("menu.editor.list.edit-prompt", "Type the line again"),
    MENU_EDITOR_LIST_REMOVE_CONFIRM("menu.editor.list.remove-confirm", "Right click again to remove it"),
    MENU_EDITOR_LIST_EMPTY("menu.editor.list.empty", "nothing yet"),
    MENU_EDITOR_ACTION_LIST("menu.editor.action-list", "Click to open the list"),

    MENU_LORE_DESCRIPTION("menu.lore.description", "Description"),
    MENU_LORE_DETAILS("menu.lore.details", "Details"),
    MENU_JOBS_ENTRY_LIMITED_TITLE("menu.jobs.entry.limited.title", "<job_name>"),
    MENU_JOBS_ENTRY_LIMITED_CRUMB("menu.jobs.entry.limited.crumb", "Job"),
    MENU_JOBS_ENTRY_LIMITED_DESCRIPTION("menu.jobs.entry.limited.description", "<caps><job_description></caps>"),
    MENU_JOBS_ENTRY_LIMITED_LEVEL_LABEL("menu.jobs.entry.limited.level.label", "You are level"),
    MENU_JOBS_ENTRY_LIMITED_LEVEL_VALUE("menu.jobs.entry.limited.level.value", "<job_level>"),
    MENU_JOBS_ENTRY_LIMITED_PLACES_LABEL("menu.jobs.entry.limited.places.label", "Places left"),
    MENU_JOBS_ENTRY_LIMITED_PLACES_VALUE("menu.jobs.entry.limited.places.value", "<job_seats_left>"),
    MENU_JOBS_ENTRY_LIMITED_ACTION(
            "menu.jobs.entry.limited.action",
            "<cta>Left click<subtext> opens it\n<cta>Right click<subtext> signs you on"),
    MENU_JOBS_ENTRY_UNLIMITED_TITLE("menu.jobs.entry.unlimited.title", "<job_name>"),
    MENU_JOBS_ENTRY_UNLIMITED_CRUMB("menu.jobs.entry.unlimited.crumb", "Job"),
    MENU_JOBS_ENTRY_UNLIMITED_DESCRIPTION("menu.jobs.entry.unlimited.description", "<caps><job_description></caps>"),
    MENU_JOBS_ENTRY_UNLIMITED_LEVEL_LABEL("menu.jobs.entry.unlimited.level.label", "You are level"),
    MENU_JOBS_ENTRY_UNLIMITED_LEVEL_VALUE("menu.jobs.entry.unlimited.level.value", "<job_level>"),
    MENU_JOBS_ENTRY_UNLIMITED_PLACES_LABEL("menu.jobs.entry.unlimited.places.label", "Places"),
    MENU_JOBS_ENTRY_UNLIMITED_PLACES_VALUE("menu.jobs.entry.unlimited.places.value", "There is room for everybody"),
    MENU_JOBS_ENTRY_UNLIMITED_ACTION(
            "menu.jobs.entry.unlimited.action",
            "<cta>Left click<subtext> opens it\n<cta>Right click<subtext> signs you on"),

    MENU_JOB_ACTION_TITLE("menu.job.action.title", "<caps><action_target></caps>"),
    MENU_JOB_ACTION_CRUMB("menu.job.action.crumb", "<caps><action_type></caps>"),
    MENU_JOB_ACTION_MONEY_LABEL("menu.job.action.money.label", "Money"),
    MENU_JOB_ACTION_MONEY_VALUE("menu.job.action.money.value", "<action_money>"),
    MENU_JOB_ACTION_EXPERIENCE_LABEL("menu.job.action.experience.label", "Experience"),
    MENU_JOB_ACTION_EXPERIENCE_VALUE("menu.job.action.experience.value", "<action_experience>"),
    MENU_JOB_ACTION_POINTS_LABEL("menu.job.action.points.label", "Points"),
    MENU_JOB_ACTION_POINTS_VALUE("menu.job.action.points.value", "<action_points>"),
    MENU_JOB_STANDING_TITLE("menu.job.standing.title", "<job_name>"),
    MENU_JOB_STANDING_CRUMB("menu.job.standing.crumb", "Job"),
    MENU_JOB_STANDING_DESCRIPTION("menu.job.standing.description", "<caps><job_description></caps>"),
    MENU_JOB_STANDING_LEVEL_LABEL("menu.job.standing.level.label", "Level"),
    MENU_JOB_STANDING_LEVEL_VALUE("menu.job.standing.level.value", "<job_level>"),
    MENU_JOB_STANDING_EXPERIENCE_LABEL("menu.job.standing.experience.label", "Experience"),
    MENU_JOB_STANDING_EXPERIENCE_VALUE("menu.job.standing.experience.value", "<job_experience>"),
    MENU_JOB_STANDING_NEXT_LABEL("menu.job.standing.next.label", "To the next level"),
    MENU_JOB_STANDING_NEXT_VALUE("menu.job.standing.next.value", "<job_remaining>"),
    MENU_JOB_STANDING_PROGRESS_LABEL("menu.job.standing.progress.label", "Progress"),
    MENU_JOB_STANDING_PROGRESS_VALUE("menu.job.standing.progress.value", "<job_progress>%"),
    MENU_JOB_REWARDS_TITLE("menu.job.rewards.title", "Rewards"),
    MENU_JOB_REWARDS_CRUMB("menu.job.rewards.crumb", "Job"),
    MENU_JOB_REWARDS_DESCRIPTION("menu.job.rewards.description", "What each level gives"),
    MENU_JOB_LEAVE_TITLE("menu.job.leave.title", "Leave this job"),
    MENU_JOB_LEAVE_CRUMB("menu.job.leave.crumb", "Job"),
    MENU_JOB_LEAVE_COST_LABEL("menu.job.leave.cost.label", "It costs"),
    MENU_JOB_LEAVE_COST_VALUE("menu.job.leave.cost.value", "<job_leave_cost>"),

    MENU_LEVELS_ENTRY_UNLOCKED_TITLE("menu.levels.entry.unlocked.title", "Level <reward_level>"),
    MENU_LEVELS_ENTRY_UNLOCKED_CRUMB("menu.levels.entry.unlocked.crumb", "Reward"),
    MENU_LEVELS_ENTRY_UNLOCKED_DESCRIPTION("menu.levels.entry.unlocked.description", "This one is yours"),
    MENU_LEVELS_ENTRY_UNLOCKED_LEVEL_LABEL("menu.levels.entry.unlocked.level.label", "You are level"),
    MENU_LEVELS_ENTRY_UNLOCKED_LEVEL_VALUE("menu.levels.entry.unlocked.level.value", "<job_level>"),
    MENU_LEVELS_ENTRY_UNCLAIMED_TITLE("menu.levels.entry.unclaimed.title", "Level <reward_level>"),
    MENU_LEVELS_ENTRY_UNCLAIMED_CRUMB("menu.levels.entry.unclaimed.crumb", "Reward"),
    MENU_LEVELS_ENTRY_UNCLAIMED_DESCRIPTION("menu.levels.entry.unclaimed.description", "Waiting for you to claim it"),
    MENU_LEVELS_ENTRY_UNCLAIMED_LEVEL_LABEL("menu.levels.entry.unclaimed.level.label", "You are level"),
    MENU_LEVELS_ENTRY_UNCLAIMED_LEVEL_VALUE("menu.levels.entry.unclaimed.level.value", "<job_level>"),
    MENU_LEVELS_ENTRY_IN_PROGRESS_TITLE("menu.levels.entry.in-progress.title", "Level <reward_level>"),
    MENU_LEVELS_ENTRY_IN_PROGRESS_CRUMB("menu.levels.entry.in-progress.crumb", "Reward"),
    MENU_LEVELS_ENTRY_IN_PROGRESS_DESCRIPTION("menu.levels.entry.in-progress.description", "The next one you reach"),
    MENU_LEVELS_ENTRY_IN_PROGRESS_LEVEL_LABEL("menu.levels.entry.in-progress.level.label", "You are level"),
    MENU_LEVELS_ENTRY_IN_PROGRESS_LEVEL_VALUE("menu.levels.entry.in-progress.level.value", "<job_level>"),
    MENU_LEVELS_ENTRY_LOCKED_TITLE("menu.levels.entry.locked.title", "Level <reward_level>"),
    MENU_LEVELS_ENTRY_LOCKED_CRUMB("menu.levels.entry.locked.crumb", "Reward"),
    MENU_LEVELS_ENTRY_LOCKED_DESCRIPTION("menu.levels.entry.locked.description", "Still ahead of you"),
    MENU_LEVELS_ENTRY_LOCKED_LEVEL_LABEL("menu.levels.entry.locked.level.label", "You are level"),
    MENU_LEVELS_ENTRY_LOCKED_LEVEL_VALUE("menu.levels.entry.locked.level.value", "<job_level>"),

    MENU_QUIT_WHAT_TITLE("menu.quit.what.title", "<job_name>"),
    MENU_QUIT_WHAT_CRUMB("menu.quit.what.crumb", "Job"),
    MENU_QUIT_WHAT_DESCRIPTION(
            "menu.quit.what.description", "The archive keeps what you did.\nComing back costs the pay grade."),
    MENU_QUIT_WHAT_LEVEL_LABEL("menu.quit.what.level.label", "Level"),
    MENU_QUIT_WHAT_LEVEL_VALUE("menu.quit.what.level.value", "<job_level>"),
    MENU_QUIT_WHAT_EXPERIENCE_LABEL("menu.quit.what.experience.label", "Experience"),
    MENU_QUIT_WHAT_EXPERIENCE_VALUE("menu.quit.what.experience.value", "<job_experience>"),
    MENU_QUIT_LEAVE_TITLE("menu.quit.leave.title", "Leave"),
    MENU_QUIT_LEAVE_CRUMB("menu.quit.leave.crumb", "Job"),
    MENU_QUIT_LEAVE_COST_LABEL("menu.quit.leave.cost.label", "It costs"),
    MENU_QUIT_LEAVE_COST_VALUE("menu.quit.leave.cost.value", "<job_leave_cost>"),
    MENU_QUIT_STAY("menu.quit.stay", "<value>Stay"),

    MENU_TOP_ENTRY_TITLE("menu.top.entry.title", "<top_name>"),
    MENU_TOP_ENTRY_CRUMB("menu.top.entry.crumb", "Top"),
    MENU_TOP_ENTRY_LEVEL_LABEL("menu.top.entry.level.label", "Level"),
    MENU_TOP_ENTRY_LEVEL_VALUE("menu.top.entry.level.value", "<top_level>"),

    MENU_BOOSTERS_KIND_PERMISSION_TITLE("menu.boosters.kind.permission.title", "<booster_multiplier>x"),
    MENU_BOOSTERS_KIND_PERMISSION_CRUMB("menu.boosters.kind.permission.crumb", "Booster"),
    MENU_BOOSTERS_KIND_PERMISSION_DESCRIPTION(
            "menu.boosters.kind.permission.description", "From a permission you hold"),
    MENU_BOOSTERS_KIND_TIMED_TITLE("menu.boosters.kind.timed.title", "<booster_multiplier>x"),
    MENU_BOOSTERS_KIND_TIMED_CRUMB("menu.boosters.kind.timed.crumb", "Booster"),
    MENU_BOOSTERS_KIND_TIMED_DESCRIPTION("menu.boosters.kind.timed.description", "Started by a command"),
    MENU_BOOSTERS_KIND_SCHEDULED_TITLE("menu.boosters.kind.scheduled.title", "<booster_multiplier>x"),
    MENU_BOOSTERS_KIND_SCHEDULED_CRUMB("menu.boosters.kind.scheduled.crumb", "Booster"),
    MENU_BOOSTERS_KIND_SCHEDULED_DESCRIPTION("menu.boosters.kind.scheduled.description", "Written on the calendar"),

    MENU_SHOP_LINE_TITLE("menu.shop.line.title", "<caps><shop_name></caps>"),
    MENU_SHOP_LINE_CRUMB("menu.shop.line.crumb", "Shop"),
    MENU_SHOP_LINE_DESCRIPTION("menu.shop.line.description", "<caps><shop_description></caps>"),
    MENU_SHOP_LINE_COST_LABEL("menu.shop.line.cost.label", "Costs"),
    MENU_SHOP_LINE_COST_VALUE("menu.shop.line.cost.value", "<shop_cost><dim> points"),
    MENU_SHOP_LINE_HELD_LABEL("menu.shop.line.held.label", "You hold"),
    MENU_SHOP_LINE_HELD_VALUE("menu.shop.line.held.value", "<player_points>"),
    MENU_SHOP_BALANCE_TITLE("menu.shop.balance.title", "<player_points> points"),
    MENU_SHOP_BALANCE_CRUMB("menu.shop.balance.crumb", "Shop"),
    MENU_SHOP_BALANCE_DESCRIPTION("menu.shop.balance.description", "Earned from the work, spent only here."),

    MENU_CONTRACTS_OFFERED_TITLE("menu.contracts.offered.title", "<contract_name>"),
    MENU_CONTRACTS_OFFERED_CRUMB("menu.contracts.offered.crumb", "Contract"),
    MENU_CONTRACTS_OFFERED_DESCRIPTION("menu.contracts.offered.description", "<caps><contract_description></caps>"),
    MENU_CONTRACTS_OFFERED_JOB_LABEL("menu.contracts.offered.job.label", "For the"),
    MENU_CONTRACTS_OFFERED_JOB_VALUE("menu.contracts.offered.job.value", "<caps><contract_job></caps>"),
    MENU_CONTRACTS_OFFERED_COST_LABEL("menu.contracts.offered.cost.label", "Costs"),
    MENU_CONTRACTS_OFFERED_COST_VALUE("menu.contracts.offered.cost.value", "<contract_cost>"),
    MENU_CONTRACTS_OFFERED_HOURS_LABEL("menu.contracts.offered.hours.label", "Runs for"),
    MENU_CONTRACTS_OFFERED_HOURS_VALUE("menu.contracts.offered.hours.value", "<contract_hours><dim> hours"),
    MENU_CONTRACTS_OFFERED_SHIFT_OPEN_LABEL("menu.contracts.offered.shift-open.label", "The working hours are"),
    MENU_CONTRACTS_OFFERED_SHIFT_OPEN_VALUE("menu.contracts.offered.shift-open.value", "open right now"),
    MENU_CONTRACTS_OFFERED_SHIFT_CLOSED_LABEL("menu.contracts.offered.shift-closed.label", "The working hours are"),
    MENU_CONTRACTS_OFFERED_SHIFT_CLOSED_VALUE("menu.contracts.offered.shift-closed.value", "closed right now"),
    MENU_CONTRACTS_OFFERED_ACTION("menu.contracts.offered.action", "<cta>Click<subtext> to read it."),
    MENU_CONTRACTS_HELD_TITLE("menu.contracts.held.title", "<contract_name>"),
    MENU_CONTRACTS_HELD_CRUMB("menu.contracts.held.crumb", "Signed"),
    MENU_CONTRACTS_HELD_HOURS_LABEL("menu.contracts.held.hours.label", "Hours left"),
    MENU_CONTRACTS_HELD_HOURS_VALUE("menu.contracts.held.hours.value", "<contract_hours_left>"),
    MENU_CONTRACTS_HELD_POINTS_LABEL("menu.contracts.held.points.label", "Points"),
    MENU_CONTRACTS_HELD_POINTS_VALUE("menu.contracts.held.points.value", "<contract_points>"),
    MENU_CONTRACTS_HELD_ACTION("menu.contracts.held.action", "<cta>Click<subtext> to manage it."),

    MENU_CONTRACT_DOCUMENT_TITLE("menu.contract.document.title", "<contract_name>"),
    MENU_CONTRACT_DOCUMENT_CRUMB("menu.contract.document.crumb", "Contract"),
    MENU_CONTRACT_DOCUMENT_DESCRIPTION("menu.contract.document.description", "<caps><contract_description></caps>"),
    MENU_CONTRACT_DOCUMENT_JOB_LABEL("menu.contract.document.job.label", "For the"),
    MENU_CONTRACT_DOCUMENT_JOB_VALUE("menu.contract.document.job.value", "<caps><contract_job></caps>"),
    MENU_CONTRACT_DOCUMENT_COST_LABEL("menu.contract.document.cost.label", "Costs"),
    MENU_CONTRACT_DOCUMENT_COST_VALUE("menu.contract.document.cost.value", "<contract_cost>"),
    MENU_CONTRACT_DOCUMENT_HOURS_LABEL("menu.contract.document.hours.label", "Runs for"),
    MENU_CONTRACT_DOCUMENT_HOURS_VALUE("menu.contract.document.hours.value", "<contract_hours><dim> hours"),
    MENU_CONTRACT_DOCUMENT_PLACES_LIMITED_LABEL("menu.contract.document.places-limited.label", "Places"),
    MENU_CONTRACT_DOCUMENT_PLACES_LIMITED_VALUE("menu.contract.document.places-limited.value", "<contract_slots>"),
    MENU_CONTRACT_DOCUMENT_PLACES_UNLIMITED_LABEL("menu.contract.document.places-unlimited.label", "Places"),
    MENU_CONTRACT_DOCUMENT_PLACES_UNLIMITED_VALUE(
            "menu.contract.document.places-unlimited.value", "There is room for everybody"),
    MENU_CONTRACT_DOCUMENT_SHIFT_OPEN_LABEL("menu.contract.document.shift-open.label", "The working hours are"),
    MENU_CONTRACT_DOCUMENT_SHIFT_OPEN_VALUE("menu.contract.document.shift-open.value", "open right now"),
    MENU_CONTRACT_DOCUMENT_SHIFT_CLOSED_LABEL("menu.contract.document.shift-closed.label", "The working hours are"),
    MENU_CONTRACT_DOCUMENT_SHIFT_CLOSED_VALUE("menu.contract.document.shift-closed.value", "closed right now"),
    MENU_CONTRACT_PROGRESS_TITLE("menu.contract.progress.title", "<contract_points> of <contract_goal> points"),
    MENU_CONTRACT_PROGRESS_CRUMB("menu.contract.progress.crumb", "Contract"),
    MENU_CONTRACT_PROGRESS_PROMOTION_LABEL("menu.contract.progress.promotion.label", "Promotion"),
    MENU_CONTRACT_PROGRESS_PROMOTION_VALUE("menu.contract.progress.promotion.value", "<contract_progress>%"),
    MENU_CONTRACT_PROGRESS_HOURS_LABEL("menu.contract.progress.hours.label", "Hours left"),
    MENU_CONTRACT_PROGRESS_HOURS_VALUE("menu.contract.progress.hours.value", "<contract_hours_left>"),
    MENU_CONTRACT_SIGN_TITLE("menu.contract.sign.title", "Sign"),
    MENU_CONTRACT_SIGN_CRUMB("menu.contract.sign.crumb", "Contract"),
    MENU_CONTRACT_SIGN_COST_LABEL("menu.contract.sign.cost.label", "It costs"),
    MENU_CONTRACT_SIGN_COST_VALUE("menu.contract.sign.cost.value", "<contract_cost>"),
    MENU_CONTRACT_CANCEL_TITLE("menu.contract.cancel.title", "Cancel"),
    MENU_CONTRACT_CANCEL_CRUMB("menu.contract.cancel.crumb", "Contract"),
    MENU_CONTRACT_CANCEL_DESCRIPTION("menu.contract.cancel.description", "What you paid to sign it stays spent."),

    MENU_REPORT_LINE_TITLE("menu.report.line.title", "<caps><report_job></caps>"),
    MENU_REPORT_LINE_CRUMB("menu.report.line.crumb", "<caps><report_currency></caps>"),
    MENU_REPORT_LINE_PAID_LABEL("menu.report.line.paid.label", "Paid"),
    MENU_REPORT_LINE_PAID_VALUE("menu.report.line.paid.value", "<report_amount>"),
    MENU_REPORT_LINE_PAYMENTS_LABEL("menu.report.line.payments.label", "Payments"),
    MENU_REPORT_LINE_PAYMENTS_VALUE("menu.report.line.payments.value", "<report_payments>"),
    MENU_REPORT_LINE_SHARE_LABEL("menu.report.line.share.label", "Share"),
    MENU_REPORT_LINE_SHARE_VALUE("menu.report.line.share.value", "<report_share><dim>% of the window"),
    MENU_REPORT_TOTAL_TITLE("menu.report.total.title", "<report_money> created"),
    MENU_REPORT_TOTAL_CRUMB("menu.report.total.crumb", "Report"),
    MENU_REPORT_TOTAL_DESCRIPTION(
            "menu.report.total.description",
            "Worked out <report_age_minutes> minutes ago.\nA window never waits for the database."),
    MENU_REPORT_TOTAL_EXPERIENCE_LABEL("menu.report.total.experience.label", "Experience"),
    MENU_REPORT_TOTAL_EXPERIENCE_VALUE("menu.report.total.experience.value", "<report_experience>"),
    MENU_REPORT_TOTAL_LINES_LABEL("menu.report.total.lines.label", "Lines"),
    MENU_REPORT_TOTAL_LINES_VALUE("menu.report.total.lines.value", "<report_lines>"),

    ZONE_WAND_NAME("zone.wand-name", "<value>Zone wand"),
    ZONE_WAND_LORE("zone.wand-lore", "<subtext>Left click a corner, right click the other."),
    ZONE_WAND_NO_ROOM(
            "zone.wand-no-room", "<etag:'ERROR'> <body>Your inventory is full, so the wand has nowhere to go."),
    ZONE_WAND_GIVEN(
            "zone.wand-given",
            "<tag:'JOBS'> <body>The wand is in your hand. Left click one corner, right click the other."),
    ZONE_CORNER_FIRST(
            "zone.corner-first",
            "<tag:'JOBS'> <body>First corner at <value><x><body>, <value><y><body>, <value><z><body>."),
    ZONE_CORNER_SECOND(
            "zone.corner-second",
            "<tag:'JOBS'> <body>Second corner at <value><x><body>, <value><y><body>, <value><z><body>."),
    ZONE_SELECTION_SIZE("zone.selection-size", "<tag:'JOBS'> <body>That box holds <value><blocks><body> blocks."),
    ZONE_SELECTION_EMPTY(
            "zone.selection-empty", "<etag:'ERROR'> <body>Mark both corners with the wand before you define a zone."),
    ZONE_DEFINED(
            "zone.defined",
            "<tag:'JOBS'> <body>The zone <value><zone><body> covers <value><blocks><body> blocks. Its file is <value><file><body>."),
    ZONE_DELETED(
            "zone.deleted",
            "<tag:'JOBS'> <body>The zone <value><zone><body> is gone, and so are the <value><blocks><body> blocks it owed back."),
    ZONE_UNKNOWN("zone.unknown", "<etag:'ERROR'> <body>No zone is called <value><input><body>."),
    ZONE_LIST_HEADER("zone.list-header", "<h:'Zones'>"),
    ZONE_LIST_LINE(
            "zone.list-line",
            "<value><zone><body> <dim>: <value><blocks><dim> blocks in <value><world><dim>, money <value><money_amount><dim>x"),
    ZONE_LIST_EMPTY("zone.list-empty", "<tag:'JOBS'> <body>No zone has been drawn yet."),
    ZONE_REQUIREMENT_ADDED(
            "zone.requirement-added",
            "<tag:'JOBS'> <body><value><zone><body> now asks for <value><requirement><body> before it pays."),
    ZONE_REQUIREMENTS_CLEARED(
            "zone.requirements-cleared", "<tag:'JOBS'> <body><value><zone><body> asks for nothing now."),
    ZONE_REGENERATED("zone.regenerated", "<tag:'JOBS'> <body>The pass put <value><blocks><body> blocks back."),
    ZONE_WRITE_FAILED(
            "zone.write-failed", "<etag:'ERROR'> <body>The zone could not be written. The console holds the reason."),
    ZONE_ASK_UNSUPPORTED(
            "zone.ask-unsupported",
            "<etag:'ERROR'> <body>This server cannot draw a name screen. Write the name after the branch instead."),
    ZONE_DISABLED("zone.disabled", "<etag:'ERROR'> <body>Work zones are switched off in the configuration."),

    DIALOG_JOIN_TITLE("dialog.join-title", "<value>Take this job?"),
    DIALOG_JOIN_BODY(
            "dialog.join-body",
            "<body>Joining <value><subject><body> costs <value><cost><body>. You keep the job until you leave it."),
    DIALOG_LEAVE_TITLE("dialog.leave-title", "<value>Leave this job?"),
    DIALOG_LEAVE_BODY(
            "dialog.leave-body",
            "<body>Leaving <value><job><body> costs <value><cost><body>. The archive keeps <value><experience><body> experience and gives part of it back if you return."),
    DIALOG_CONTRACT_TITLE("dialog.contract-title", "<value>Sign this contract?"),
    DIALOG_CONTRACT_BODY(
            "dialog.contract-body",
            "<body>Signing <value><subject><body> costs <value><cost><body>. Nothing is refunded if you cancel it."),
    DIALOG_ZONE_TITLE("dialog.zone-title", "<value>Name this zone"),
    DIALOG_ZONE_LABEL("dialog.zone-label", "<body>Zone name"),
    DIALOG_BUTTON_YES("dialog.button-yes", "<value>Yes"),
    DIALOG_BUTTON_NO("dialog.button-no", "<value>No"),

    SIGN_JOIN_1("sign.join.1", "<value>[Jobs]"),
    SIGN_JOIN_2("sign.join.2", "<value><job>"),
    SIGN_JOIN_3("sign.join.3", "<dim><workers> working"),
    SIGN_JOIN_4("sign.join.4", "<subtext>Click to join"),
    SIGN_TOP_1("sign.top.1", "<value>[Top]"),
    SIGN_TOP_2("sign.top.2", "<value><job>"),
    SIGN_TOP_3("sign.top.3", "<dim>#<place> <value><player>"),
    SIGN_TOP_4("sign.top.4", "<dim>level <value><level_number>"),
    SIGN_HUNG("sign.hung", "<tag:'JOBS'> <body>That is a <value><kind><body> sign for <value><job><body> now."),
    SIGN_TAKEN_DOWN("sign.taken-down", "<tag:'JOBS'> <body>The sign is gone."),
    SIGN_NO_PERMISSION("sign.no-permission", "<etag:'ERROR'> <body>You may not hang or take down a job sign."),
    SIGN_UNREADABLE(
            "sign.unreadable",
            "<etag:'ERROR'> <body>The second line says <value><input><body>. Write the word join and a job, or the word top, a job and a place."),
    SIGN_UPDATED("sign.updated", "<tag:'JOBS'> <body><value><signs><body> signs were written again."),

    CHAT_FORMAT("chat.format", "<dim>[<value><jobs><dim>] <body><name><dim>: <body><message>"),
    CHAT_PREFIX_SEPARATOR("chat.separator", "<dim>/"),

    REQUIREMENT_NOT_MET("requirement.not-met", "<etag:'ERROR'> <body>You do not meet what this asks for."),

    LANGUAGE_CURRENT("language.current", "<tag:'JOBS'> <body>You read this in <value><language><body>."),
    LANGUAGE_CHOICES("language.choices", "<tag:'JOBS'> <body>You may read it in <value><languages><body>."),
    LANGUAGE_CHANGED("language.changed", "<tag:'JOBS'> <body>You now read this in <value><language><body>."),
    LANGUAGE_ALREADY("language.already", "<tag:'JOBS'> <body>You already read this in <value><language><body>."),
    LANGUAGE_RESET("language.reset", "<tag:'JOBS'> <body>You no longer have a language of your own."),
    LANGUAGE_SEPARATOR("language.separator", "<dim>, "),
    LANGUAGE_UNKNOWN(
            "language.unknown",
            "<etag:'ERROR'> <body>This server has no <value><input><body>. It has <value><languages><body>."),
    LANGUAGE_FORCED(
            "language.forced",
            "<etag:'ERROR'> <body>This server reads one language, and it is <value><language><body>."),
    LANGUAGE_SET_PLAYER("language.set-player", "<tag:'JOBS'> <value><player><body> now reads <value><language><body>."),
    LANGUAGE_SET_PLAYER_AWAY(
            "language.set-player-away",
            "<tag:'JOBS'> <value><player><body> is away and reads <value><language><body> from their next join."),
    LANGUAGE_RESET_PLAYER(
            "language.reset-player", "<tag:'JOBS'> <value><player><body> no longer has a language of their own."),
    LANGUAGE_RESET_PLAYER_AWAY(
            "language.reset-player-away",
            "<tag:'JOBS'> <value><player><body> is away, and their language is cleared at their next join."),
    LANGUAGE_FORCED_ANYWAY(
            "language.forced-anyway",
            "<tag:'JOBS'> <body>It is kept, and everyone reads <value><language><body> while that is forced."),
    LANGUAGE_UNKNOWN_PLAYER(
            "language.unknown-player", "<etag:'ERROR'> <body>Nobody called <value><input><body> has played here."),

    COMMAND_NO_PERMISSION("command.no-permission", "<etag:'ERROR'> <body>You do not have permission to do that."),

    COMMAND_PLAYER_ONLY("command.player-only", "<etag:'ERROR'> <body>Only a player can run this command."),
    COMMAND_INVALID_VALUE(
            "command.invalid-value",
            "<etag:'ERROR'> <body><value><input><body> is not a valid <value><argument><body>."),
    COMMAND_INVALID_VALUE_WHY(
            "command.invalid-value-why",
            "<etag:'ERROR'> <body><value><input><body> is not a valid <value><argument><body>: <subtext><reason>"),
    COMMAND_NOT_ONE_OF(
            "command.not-one-of",
            "<etag:'ERROR'> <body><value><input><body> is not a valid <value><argument><body>. Try one of <value><allowed><body>."),
    COMMAND_INVALID_ARGUMENT("command.invalid-argument", "<etag:'ERROR'> <body><detail>"),
    COMMAND_BAD_ARGUMENT("command.bad-argument", "<etag:'ERROR'> <body>That argument is not valid."),
    COMMAND_INTERNAL_ERROR(
            "command.internal-error",
            "<etag:'ERROR'> <body>Something went wrong while running this command. The console holds the reason."),
    COMMAND_ON_COOLDOWN(
            "command.on-cooldown", "<etag:'ERROR'> <body>Wait <value><time><body> before you use this again."),
    COMMAND_USAGE_HEADER("command.usage-header", "<h:'Usage'>"),
    COMMAND_HELP_HEADER(
            "command.help-header", "<h:'Help'> <dim>/<value><command> <dim>(<value><page><dim>/<value><pages><dim>)"),
    COMMAND_HELP_ENTRY("command.help-entry", "<value>/<command><dim><arguments> • <subtext><description>"),
    COMMAND_HELP_ENTRY_BARE("command.help-entry-bare", "<value>/<command><dim><arguments>"),
    COMMAND_HELP_FILL_HINT("command.help-fill-hint", "<subtext>Click to write this command."),
    COMMAND_HELP_PAGE_HINT("command.help-page-hint", "<subtext>Page <value><page>"),
    COMMAND_HELP_PREVIOUS("command.help-previous", "<value>« previous"),
    COMMAND_HELP_NEXT("command.help-next", "<value>next »");

    public static final String DOCTOR_CHECKS = "admin.doctor.check";

    private final String path;
    private final String defaultTemplate;

    Keys(String path, String defaultTemplate) {
        this.path = path;
        this.defaultTemplate = defaultTemplate;
    }

    @Override
    public String path() {
        return path;
    }

    @Override
    public String defaultTemplate() {
        return defaultTemplate;
    }
}
