package com.meatproxy.habittracker.core.designsystem.icons

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector

@Immutable
data class HabitIconEntry(
    val key: String,
    val label: String,
    val category: String,
    val keywords: List<String>,
    val icon: ImageVector,
)

@Immutable
data class EmojiEntry(
    val emoji: String,
    val keywords: String,
    val category: String,
)

/**
 * 210+ uniform Material Rounded vector icons with English keyword search,
 * plus curated searchable emojis for the unified Icon + Emoji Picker.
 */
object HabitIconRegistry {

    val allIcons: List<HabitIconEntry> = listOf(
        // --- Fitness & Sports (26) ---
        HabitIconEntry("fitness_center", "Weights", "Fitness", listOf("gym", "lift", "workout", "strength", "dumbbell", "muscle"), Icons.Rounded.FitnessCenter),
        HabitIconEntry("directions_run", "Running", "Fitness", listOf("run", "jog", "cardio", "marathon", "sprint", "exercise"), Icons.AutoMirrored.Rounded.DirectionsRun),
        HabitIconEntry("directions_walk", "Walking", "Fitness", listOf("walk", "steps", "stroll", "hike", "cardio"), Icons.AutoMirrored.Rounded.DirectionsWalk),
        HabitIconEntry("directions_bike", "Cycling", "Fitness", listOf("bike", "cycle", "bicycle", "spin", "ride"), Icons.AutoMirrored.Rounded.DirectionsBike),
        HabitIconEntry("pool", "Swimming", "Fitness", listOf("swim", "pool", "water", "laps"), Icons.Rounded.Pool),
        HabitIconEntry("self_improvement", "Yoga", "Fitness", listOf("yoga", "stretch", "meditate", "mindfulness", "zen", "pose"), Icons.Rounded.SelfImprovement),
        HabitIconEntry("hiking", "Hiking", "Fitness", listOf("hike", "trail", "mountain", "nature", "trek"), Icons.Rounded.Hiking),
        HabitIconEntry("sports_basketball", "Basketball", "Fitness", listOf("basketball", "hoops", "sport", "ball"), Icons.Rounded.SportsBasketball),
        HabitIconEntry("sports_soccer", "Soccer", "Fitness", listOf("soccer", "football", "sport", "ball"), Icons.Rounded.SportsSoccer),
        HabitIconEntry("sports_tennis", "Tennis", "Fitness", listOf("tennis", "racket", "sport"), Icons.Rounded.SportsTennis),
        HabitIconEntry("sports_volleyball", "Volleyball", "Fitness", listOf("volleyball", "sport"), Icons.Rounded.SportsVolleyball),
        HabitIconEntry("sports_golf", "Golf", "Fitness", listOf("golf", "sport"), Icons.Rounded.SportsGolf),
        HabitIconEntry("sports_martial_arts", "Martial Arts", "Fitness", listOf("karate", "mma", "boxing", "judo", "bjj", "kick"), Icons.Rounded.SportsMartialArts),
        HabitIconEntry("sports_gymnastics", "Gymnastics", "Fitness", listOf("stretch", "flexibility", "calisthenics", "core"), Icons.Rounded.SportsGymnastics),
        HabitIconEntry("sports_handball", "Handball", "Fitness", listOf("handball", "sport", "throw"), Icons.Rounded.SportsHandball),
        HabitIconEntry("sports_baseball", "Baseball", "Fitness", listOf("baseball", "softball", "sport"), Icons.Rounded.SportsBaseball),
        HabitIconEntry("sports_football", "Football", "Fitness", listOf("football", "nfl", "rugby", "sport"), Icons.Rounded.SportsFootball),
        HabitIconEntry("sports_hockey", "Hockey", "Fitness", listOf("hockey", "ice", "sport"), Icons.Rounded.SportsHockey),
        HabitIconEntry("sports_cricket", "Cricket", "Fitness", listOf("cricket", "sport"), Icons.Rounded.SportsCricket),
        HabitIconEntry("downhill_skiing", "Skiing", "Fitness", listOf("ski", "snow", "winter", "sport"), Icons.Rounded.DownhillSkiing),
        HabitIconEntry("snowboarding", "Snowboard", "Fitness", listOf("snowboard", "winter", "sport"), Icons.Rounded.Snowboarding),
        HabitIconEntry("skateboarding", "Skate", "Fitness", listOf("skate", "skateboard", "board"), Icons.Rounded.Skateboarding),
        HabitIconEntry("surfing", "Surfing", "Fitness", listOf("surf", "ocean", "wave"), Icons.Rounded.Surfing),
        HabitIconEntry("rowing", "Rowing", "Fitness", listOf("row", "kayak", "erg", "boat"), Icons.Rounded.Rowing),
        HabitIconEntry("kayaking", "Kayaking", "Fitness", listOf("kayak", "paddle", "water"), Icons.Rounded.Kayaking),
        HabitIconEntry("nordic_walking", "Nordic Walk", "Fitness", listOf("walk", "poles", "outdoor"), Icons.Rounded.NordicWalking),

        // --- Health & Wellness (24) ---
        HabitIconEntry("water_drop", "Hydration", "Health", listOf("water", "drink", "hydrate", "glasses", "fluid"), Icons.Rounded.WaterDrop),
        HabitIconEntry("favorite", "Heart Health", "Health", listOf("heart", "love", "health", "cardio", "pulse"), Icons.Rounded.Favorite),
        HabitIconEntry("monitor_heart", "Vitals", "Health", listOf("pulse", "bpm", "health", "checkup", "ecg"), Icons.Rounded.MonitorHeart),
        HabitIconEntry("bedtime", "Sleep", "Health", listOf("sleep", "bed", "night", "rest", "moon", "insomnia"), Icons.Rounded.Bedtime),
        HabitIconEntry("wb_sunny", "Sunlight", "Health", listOf("sun", "morning", "vitamin d", "wake", "daylight"), Icons.Rounded.WbSunny),
        HabitIconEntry("wb_twilight", "Early Wake", "Health", listOf("sunrise", "sunset", "morning", "evening", "routine"), Icons.Rounded.WbTwilight),
        HabitIconEntry("medication", "Medication", "Health", listOf("pills", "vitamins", "supplements", "medicine", "meds"), Icons.Rounded.Medication),
        HabitIconEntry("vaccines", "Injection", "Health", listOf("medicine", "insulin", "health", "shot"), Icons.Rounded.Vaccines),
        HabitIconEntry("healing", "Recovery", "Health", listOf("heal", "bandage", "care", "physio", "rehab"), Icons.Rounded.Healing),
        HabitIconEntry("medical_services", "First Aid", "Health", listOf("doctor", "health", "medical", "kit"), Icons.Rounded.MedicalServices),
        HabitIconEntry("spa", "Skincare", "Health", listOf("skin", "spa", "relax", "self care", "wellness", "massage"), Icons.Rounded.Spa),
        HabitIconEntry("face_retouching_natural", "Face Care", "Health", listOf("skincare", "sunscreen", "moisturize", "beauty"), Icons.Rounded.FaceRetouchingNatural),
        HabitIconEntry("clean_hands", "Hygiene", "Health", listOf("wash", "hands", "clean", "soap", "hygiene"), Icons.Rounded.CleanHands),
        HabitIconEntry("shower", "Cold Shower", "Health", listOf("shower", "bath", "cold", "clean", "wash"), Icons.Rounded.Shower),
        HabitIconEntry("bathtub", "Bath", "Health", listOf("bath", "relax", "soak"), Icons.Rounded.Bathtub),
        HabitIconEntry("air", "Breathing", "Health", listOf("breath", "breathe", "wim hof", "lungs", "calm", "air"), Icons.Rounded.Air),
        HabitIconEntry("monitor_weight", "Weight", "Health", listOf("scale", "weight", "weigh", "bmi", "body"), Icons.Rounded.MonitorWeight),
        HabitIconEntry("accessibility_new", "Posture", "Health", listOf("posture", "stand", "stretch", "body", "ergonomic"), Icons.Rounded.AccessibilityNew),
        HabitIconEntry("visibility", "Eye Rest", "Health", listOf("eyes", "vision", "20-20-20", "screen break"), Icons.Rounded.Visibility),
        HabitIconEntry("hearing", "Listening", "Health", listOf("ear", "listen", "audio", "podcast"), Icons.Rounded.Hearing),
        HabitIconEntry("bloodtype", "Blood", "Health", listOf("blood", "glucose", "donate", "health"), Icons.Rounded.Bloodtype),
        HabitIconEntry("psychology", "Mental Health", "Health", listOf("mind", "brain", "therapy", "mental", "focus", "think"), Icons.Rounded.Psychology),
        HabitIconEntry("mood", "Mood Check", "Health", listOf("happy", "smile", "gratitude", "mood", "emotion"), Icons.Rounded.Mood),
        HabitIconEntry("sentiment_very_satisfied", "Positivity", "Health", listOf("joy", "smile", "positive", "affirmation"), Icons.Rounded.SentimentVerySatisfied),

        // --- Food & Nutrition (20) ---
        HabitIconEntry("restaurant", "Healthy Meal", "Nutrition", listOf("eat", "food", "meal", "dinner", "lunch", "diet"), Icons.Rounded.Restaurant),
        HabitIconEntry("local_dining", "Nutrition", "Nutrition", listOf("fork", "knife", "meal", "eat", "cook"), Icons.Rounded.LocalDining),
        HabitIconEntry("egg_alt", "Protein", "Nutrition", listOf("egg", "breakfast", "protein", "macros"), Icons.Rounded.EggAlt),
        HabitIconEntry("bakery_dining", "Baking", "Nutrition", listOf("bread", "bake", "carbs", "breakfast"), Icons.Rounded.BakeryDining),
        HabitIconEntry("ramen_dining", "Soup / Bowl", "Nutrition", listOf("ramen", "noodles", "bowl", "lunch"), Icons.Rounded.RamenDining),
        HabitIconEntry("rice_bowl", "Whole Grains", "Nutrition", listOf("rice", "bowl", "healthy", "meal prep"), Icons.Rounded.RiceBowl),
        HabitIconEntry("local_cafe", "Coffee / Tea", "Nutrition", listOf("coffee", "tea", "caffeine", "mug", "cup"), Icons.Rounded.LocalCafe),
        HabitIconEntry("emoji_food_beverage", "Tea", "Nutrition", listOf("tea", "matcha", "herbal", "warm", "drink"), Icons.Rounded.EmojiFoodBeverage),
        HabitIconEntry("local_grocery_store", "Groceries", "Nutrition", listOf("shop", "grocery", "cart", "veggies", "market"), Icons.Rounded.LocalGroceryStore),
        HabitIconEntry("kitchen", "Meal Prep", "Nutrition", listOf("fridge", "cook", "meal prep", "kitchen"), Icons.Rounded.Kitchen),
        HabitIconEntry("blender", "Smoothie", "Nutrition", listOf("smoothie", "shake", "protein", "blend", "juice"), Icons.Rounded.Blender),
        HabitIconEntry("coffee_maker", "Brew Coffee", "Nutrition", listOf("coffee", "espresso", "brew", "morning"), Icons.Rounded.CoffeeMaker),
        HabitIconEntry("eco", "Plant Based", "Nutrition", listOf("vegan", "vegetarian", "salad", "green", "leaf", "organic"), Icons.Rounded.Eco),
        HabitIconEntry("breakfast_dining", "Breakfast", "Nutrition", listOf("fruit", "healthy", "breakfast", "snack"), Icons.Rounded.BreakfastDining),
        HabitIconEntry("set_meal", "Fish / Omega", "Nutrition", listOf("fish", "meal", "omega", "healthy"), Icons.Rounded.SetMeal),
        HabitIconEntry("soup_kitchen", "Cooking", "Nutrition", listOf("cook", "home", "soup", "dinner"), Icons.Rounded.SoupKitchen),
        HabitIconEntry("lunch_dining", "Lunch", "Nutrition", listOf("burger", "lunch", "fast food"), Icons.Rounded.LunchDining),
        HabitIconEntry("local_pizza", "Pizza", "Nutrition", listOf("pizza", "cheat", "junk"), Icons.Rounded.LocalPizza),
        HabitIconEntry("icecream", "Sweets", "Nutrition", listOf("sugar", "dessert", "ice cream", "treat"), Icons.Rounded.Icecream),
        HabitIconEntry("cake", "Dessert", "Nutrition", listOf("cake", "sugar", "birthday", "sweet"), Icons.Rounded.Cake),

        // --- Quit / Abstinence (14) ---
        HabitIconEntry("smoke_free", "No Smoking", "Quit", listOf("quit", "smoke", "cigarette", "vape", "nicotine", "clean"), Icons.Rounded.SmokeFree),
        HabitIconEntry("no_drinks", "No Alcohol", "Quit", listOf("quit", "alcohol", "sober", "beer", "wine", "drink", "dry"), Icons.Rounded.NoDrinks),
        HabitIconEntry("no_food", "Fasting", "Quit", listOf("fast", "intermittent", "no snacks", "diet", "quit"), Icons.Rounded.NoFood),
        HabitIconEntry("phonelink_off", "Digital Detox", "Quit", listOf("phone", "screen", "detox", "no scrolling", "offline"), Icons.Rounded.PhonelinkOff),
        HabitIconEntry("do_not_disturb_on", "No Distraction", "Quit", listOf("block", "stop", "quit", "avoid", "focus"), Icons.Rounded.DoNotDisturbOn),
        HabitIconEntry("block", "Quit Habit", "Quit", listOf("stop", "quit", "avoid", "ban", "abstain", "clean"), Icons.Rounded.Block),
        HabitIconEntry("money_off", "No Spend", "Quit", listOf("spend", "save", "budget", "no buy", "frugal"), Icons.Rounded.MoneyOff),
        HabitIconEntry("videogame_asset_off", "Less Gaming", "Quit", listOf("game", "gaming", "quit", "limit"), Icons.Rounded.VideogameAssetOff),
        HabitIconEntry("tv_off", "No TV", "Quit", listOf("tv", "netflix", "screen", "quit"), Icons.Rounded.TvOff),
        HabitIconEntry("notifications_off", "Quiet Time", "Quit", listOf("mute", "silent", "focus", "dnd"), Icons.Rounded.NotificationsOff),
        HabitIconEntry("shield", "Self Control", "Quit", listOf("shield", "protect", "discipline", "sober", "clean"), Icons.Rounded.Shield),
        HabitIconEntry("verified_user", "Clean Streak", "Quit", listOf("clean", "sober", "verified", "discipline"), Icons.Rounded.VerifiedUser),
        HabitIconEntry("no_meals", "No Late Eating", "Quit", listOf("fasting", "no snacks", "midnight"), Icons.Rounded.NoMeals),
        HabitIconEntry("mobile_off", "Phone Free", "Quit", listOf("phone", "detox", "bedtime", "offline"), Icons.Rounded.MobileOff),

        // --- Productivity & Work (26) ---
        HabitIconEntry("check_circle", "Check-in", "Productivity", listOf("check", "done", "task", "habit", "complete"), Icons.Rounded.CheckCircle),
        HabitIconEntry("task_alt", "Complete Task", "Productivity", listOf("task", "todo", "done", "tick"), Icons.Rounded.TaskAlt),
        HabitIconEntry("checklist", "Checklist", "Productivity", listOf("list", "todo", "plan", "tasks"), Icons.Rounded.Checklist),
        HabitIconEntry("work", "Deep Work", "Productivity", listOf("work", "job", "career", "briefcase", "office"), Icons.Rounded.Work),
        HabitIconEntry("laptop_mac", "Computer", "Productivity", listOf("laptop", "work", "code", "study", "desk"), Icons.Rounded.LaptopMac),
        HabitIconEntry("code", "Coding", "Productivity", listOf("code", "programming", "dev", "software", "github"), Icons.Rounded.Code),
        HabitIconEntry("terminal", "Terminal", "Productivity", listOf("cli", "bash", "linux", "code", "hack"), Icons.Rounded.Terminal),
        HabitIconEntry("timer", "Pomodoro", "Productivity", listOf("timer", "pomodoro", "focus", "stopwatch", "time"), Icons.Rounded.Timer),
        HabitIconEntry("hourglass_bottom", "Focus Block", "Productivity", listOf("time", "focus", "deep work", "hourglass"), Icons.Rounded.HourglassBottom),
        HabitIconEntry("alarm", "Alarm", "Productivity", listOf("wake", "alarm", "morning", "early", "clock"), Icons.Rounded.Alarm),
        HabitIconEntry("schedule", "Schedule", "Productivity", listOf("clock", "time", "plan", "routine"), Icons.Rounded.Schedule),
        HabitIconEntry("calendar_month", "Planning", "Productivity", listOf("calendar", "plan", "review", "weekly"), Icons.Rounded.CalendarMonth),
        HabitIconEntry("edit_note", "Journaling", "Productivity", listOf("write", "journal", "diary", "notes", "log"), Icons.Rounded.EditNote),
        HabitIconEntry("draw", "Writing", "Productivity", listOf("write", "pen", "essay", "blog", "draft"), Icons.Rounded.Draw),
        HabitIconEntry("mail", "Inbox Zero", "Productivity", listOf("email", "inbox", "mail", "messages"), Icons.Rounded.Mail),
        HabitIconEntry("mark_email_read", "Clear Email", "Productivity", listOf("inbox", "zero", "email", "read"), Icons.Rounded.MarkEmailRead),
        HabitIconEntry("rocket_launch", "Side Project", "Productivity", listOf("launch", "startup", "project", "ship", "goal"), Icons.Rounded.RocketLaunch),
        HabitIconEntry("flag", "Milestone", "Productivity", listOf("goal", "target", "flag", "milestone"), Icons.Rounded.Flag),
        HabitIconEntry("track_changes", "Target", "Productivity", listOf("target", "bullseye", "focus", "goal"), Icons.Rounded.TrackChanges),
        HabitIconEntry("bolt", "Energy", "Productivity", listOf("fast", "energy", "power", "spark", "action"), Icons.Rounded.Bolt),
        HabitIconEntry("lightbulb", "Ideas", "Productivity", listOf("idea", "brainstorm", "think", "creative"), Icons.Rounded.Lightbulb),
        HabitIconEntry("trending_up", "Growth", "Productivity", listOf("grow", "progress", "chart", "improve"), Icons.AutoMirrored.Rounded.TrendingUp),
        HabitIconEntry("insights", "Review", "Productivity", listOf("analytics", "review", "reflect", "stats"), Icons.Rounded.Insights),
        HabitIconEntry("folder_open", "Organize", "Productivity", listOf("files", "organize", "tidy", "folder"), Icons.Rounded.FolderOpen),
        HabitIconEntry("inventory_2", "Declutter", "Productivity", listOf("box", "archive", "declutter", "minimal"), Icons.Rounded.Inventory2),
        HabitIconEntry("backup", "Backup", "Productivity", listOf("cloud", "save", "backup", "sync"), Icons.Rounded.Backup),

        // --- Learning & Reading (18) ---
        HabitIconEntry("menu_book", "Reading", "Learning", listOf("read", "book", "pages", "study", "novel"), Icons.AutoMirrored.Rounded.MenuBook),
        HabitIconEntry("auto_stories", "Book", "Learning", listOf("book", "read", "story", "pages"), Icons.Rounded.AutoStories),
        HabitIconEntry("school", "Studying", "Learning", listOf("study", "school", "college", "course", "learn", "exam"), Icons.Rounded.School),
        HabitIconEntry("translate", "Language", "Learning", listOf("language", "spanish", "french", "german", "japanese", "vocab", "duolingo"), Icons.Rounded.Translate),
        HabitIconEntry("language", "Global", "Learning", listOf("world", "language", "culture", "web"), Icons.Rounded.Language),
        HabitIconEntry("science", "Science", "Learning", listOf("science", "lab", "chemistry", "experiment"), Icons.Rounded.Science),
        HabitIconEntry("calculate", "Math", "Learning", listOf("math", "numbers", "finance", "calc"), Icons.Rounded.Calculate),
        HabitIconEntry("biotech", "Research", "Learning", listOf("research", "biology", "microscope", "study"), Icons.Rounded.Biotech),
        HabitIconEntry("history_edu", "Writing / Essay", "Learning", listOf("quill", "history", "write", "literature"), Icons.Rounded.HistoryEdu),
        HabitIconEntry("quiz", "Flashcards", "Learning", listOf("anki", "flashcards", "quiz", "practice", "memory"), Icons.Rounded.Quiz),
        HabitIconEntry("podcasts", "Podcast", "Learning", listOf("podcast", "audio", "listen", "learn"), Icons.Rounded.Podcasts),
        HabitIconEntry("newspaper", "News", "Learning", listOf("news", "article", "read", "daily"), Icons.Rounded.Newspaper),
        HabitIconEntry("library_books", "Library", "Learning", listOf("books", "reading", "study", "notes"), Icons.AutoMirrored.Rounded.LibraryBooks),
        HabitIconEntry("record_voice_over", "Speaking", "Learning", listOf("speech", "voice", "practice", "language", "pronunciation"), Icons.Rounded.RecordVoiceOver),
        HabitIconEntry("extension", "Puzzles", "Learning", listOf("puzzle", "chess", "logic", "brain", "game"), Icons.Rounded.Extension),
        HabitIconEntry("memory", "Brain Training", "Learning", listOf("memory", "cpu", "tech", "logic"), Icons.Rounded.Memory),
        HabitIconEntry("architecture", "Design", "Learning", listOf("design", "draw", "draft", "cad", "art"), Icons.Rounded.Architecture),
        HabitIconEntry("engineering", "Engineering", "Learning", listOf("build", "engineer", "gear", "maker"), Icons.Rounded.Engineering),

        // --- Finance & Money (14) ---
        HabitIconEntry("savings", "Saving Money", "Finance", listOf("save", "piggy", "bank", "money", "finance", "budget"), Icons.Rounded.Savings),
        HabitIconEntry("attach_money", "Money", "Finance", listOf("dollar", "cash", "income", "finance", "earn"), Icons.Rounded.AttachMoney),
        HabitIconEntry("account_balance", "Banking", "Finance", listOf("bank", "invest", "finance", "wealth"), Icons.Rounded.AccountBalance),
        HabitIconEntry("account_balance_wallet", "Budget", "Finance", listOf("wallet", "budget", "expense", "track"), Icons.Rounded.AccountBalanceWallet),
        HabitIconEntry("credit_card", "Expenses", "Finance", listOf("card", "spend", "expense", "log"), Icons.Rounded.CreditCard),
        HabitIconEntry("receipt_long", "Track Receipts", "Finance", listOf("receipt", "log", "expense", "taxes"), Icons.AutoMirrored.Rounded.ReceiptLong),
        HabitIconEntry("show_chart", "Investing", "Finance", listOf("stocks", "invest", "etf", "market", "chart"), Icons.AutoMirrored.Rounded.ShowChart),
        HabitIconEntry("pie_chart", "Portfolio", "Finance", listOf("budget", "allocation", "finance", "chart"), Icons.Rounded.PieChart),
        HabitIconEntry("currency_bitcoin", "Crypto", "Finance", listOf("bitcoin", "crypto", "invest"), Icons.Rounded.CurrencyBitcoin),
        HabitIconEntry("paid", "Income", "Finance", listOf("paid", "salary", "coin", "save"), Icons.Rounded.Paid),
        HabitIconEntry("payments", "Bills", "Finance", listOf("pay", "bills", "cash", "rent"), Icons.Rounded.Payments),
        HabitIconEntry("shopping_bag", "Shopping", "Finance", listOf("shop", "buy", "bag"), Icons.Rounded.ShoppingBag),
        HabitIconEntry("volunteer_activism", "Charity", "Finance", listOf("give", "donate", "kindness", "charity"), Icons.Rounded.VolunteerActivism),
        HabitIconEntry("workspace_premium", "Achievement", "Finance", listOf("award", "medal", "badge", "goal"), Icons.Rounded.WorkspacePremium),

        // --- Creative & Hobbies (20) ---
        HabitIconEntry("palette", "Painting", "Creative", listOf("art", "paint", "draw", "color", "sketch"), Icons.Rounded.Palette),
        HabitIconEntry("brush", "Drawing", "Creative", listOf("brush", "art", "illustrate", "sketch"), Icons.Rounded.Brush),
        HabitIconEntry("music_note", "Music", "Creative", listOf("music", "practice", "instrument", "song", "sing"), Icons.Rounded.MusicNote),
        HabitIconEntry("piano", "Piano", "Creative", listOf("piano", "keys", "music", "practice"), Icons.Rounded.Piano),
        HabitIconEntry("headphones", "Audio", "Creative", listOf("headphones", "music", "focus", "audiobook"), Icons.Rounded.Headphones),
        HabitIconEntry("mic", "Singing / Voice", "Creative", listOf("mic", "sing", "podcast", "record"), Icons.Rounded.Mic),
        HabitIconEntry("photo_camera", "Photography", "Creative", listOf("camera", "photo", "picture", "shoot"), Icons.Rounded.PhotoCamera),
        HabitIconEntry("videocam", "Video", "Creative", listOf("video", "film", "youtube", "vlog", "record"), Icons.Rounded.Videocam),
        HabitIconEntry("movie", "Film", "Creative", listOf("movie", "cinema", "watch", "edit"), Icons.Rounded.Movie),
        HabitIconEntry("theater_comedy", "Acting", "Creative", listOf("drama", "improv", "comedy", "theater"), Icons.Rounded.TheaterComedy),
        HabitIconEntry("sports_esports", "Gaming", "Creative", listOf("game", "controller", "play", "esports"), Icons.Rounded.SportsEsports),
        HabitIconEntry("casino", "Board Games", "Creative", listOf("dice", "board game", "fun", "play"), Icons.Rounded.Casino),
        HabitIconEntry("auto_fix_high", "Create", "Creative", listOf("magic", "create", "sparkle", "polish"), Icons.Rounded.AutoFixHigh),
        HabitIconEntry("color_lens", "Color", "Creative", listOf("art", "design", "color"), Icons.Rounded.ColorLens),
        HabitIconEntry("content_cut", "Crafts", "Creative", listOf("scissors", "craft", "diy", "sewing"), Icons.Rounded.ContentCut),
        HabitIconEntry("build", "DIY / Maker", "Creative", listOf("wrench", "fix", "repair", "diy", "build"), Icons.Rounded.Build),
        HabitIconEntry("handyman", "Woodworking", "Creative", listOf("tools", "build", "fix", "craft"), Icons.Rounded.Handyman),
        HabitIconEntry("camera_roll", "Memories", "Creative", listOf("photos", "album", "journal"), Icons.Rounded.CameraRoll),
        HabitIconEntry("lyrics", "Songwriting", "Creative", listOf("lyrics", "music", "write", "sing"), Icons.Rounded.Lyrics),
        HabitIconEntry("queue_music", "Playlist", "Creative", listOf("music", "listen", "playlist"), Icons.AutoMirrored.Rounded.QueueMusic),

        // --- Home, Chores & Pets (20) ---
        HabitIconEntry("home", "Home", "Home", listOf("house", "home", "chore", "tidy"), Icons.Rounded.Home),
        HabitIconEntry("cleaning_services", "Cleaning", "Home", listOf("clean", "broom", "sweep", "tidy", "chores"), Icons.Rounded.CleaningServices),
        HabitIconEntry("local_laundry_service", "Laundry", "Home", listOf("wash", "clothes", "laundry", "chore"), Icons.Rounded.LocalLaundryService),
        HabitIconEntry("bed", "Make Bed", "Home", listOf("bed", "morning", "tidy", "sleep"), Icons.Rounded.Bed),
        HabitIconEntry("chair", "Living Room", "Home", listOf("tidy", "relax", "couch", "home"), Icons.Rounded.Chair),
        HabitIconEntry("delete_outline", "Take Out Trash", "Home", listOf("trash", "garbage", "recycle", "chore"), Icons.Rounded.DeleteOutline),
        HabitIconEntry("recycling", "Recycle", "Home", listOf("recycle", "green", "eco", "trash"), Icons.Rounded.Recycling),
        HabitIconEntry("yard", "Plants / Garden", "Home", listOf("plant", "water", "garden", "flower", "nature"), Icons.Rounded.Yard),
        HabitIconEntry("local_florist", "Flowers", "Home", listOf("flower", "plant", "garden", "nature"), Icons.Rounded.LocalFlorist),
        HabitIconEntry("grass", "Lawn", "Home", listOf("grass", "yard", "garden", "mow"), Icons.Rounded.Grass),
        HabitIconEntry("pets", "Pet Care", "Home", listOf("dog", "cat", "pet", "walk", "feed", "paw"), Icons.Rounded.Pets),
        HabitIconEntry("cruelty_free", "Animals", "Home", listOf("rabbit", "bunny", "pet", "vegan"), Icons.Rounded.CrueltyFree),
        HabitIconEntry("iron", "Ironing", "Home", listOf("iron", "clothes", "chore"), Icons.Rounded.Iron),
        HabitIconEntry("countertops", "Dishes", "Home", listOf("dishes", "sink", "kitchen", "clean"), Icons.Rounded.Countertops),
        HabitIconEntry("light_mode", "Daytime", "Home", listOf("light", "sun", "morning", "open blinds"), Icons.Rounded.LightMode),
        HabitIconEntry("dark_mode", "Wind Down", "Home", listOf("night", "moon", "evening", "routine"), Icons.Rounded.DarkMode),
        HabitIconEntry("lock", "Lock Up", "Home", listOf("lock", "security", "night", "check"), Icons.Rounded.Lock),
        HabitIconEntry("key", "Keys", "Home", listOf("key", "home", "car"), Icons.Rounded.Key),
        HabitIconEntry("electric_bolt", "Save Energy", "Home", listOf("power", "unplug", "eco", "electric"), Icons.Rounded.ElectricBolt),
        HabitIconEntry("thermostat", "Temperature", "Home", listOf("temp", "heat", "cold", "home"), Icons.Rounded.Thermostat),

        // --- Social & Relationships (14) ---
        HabitIconEntry("people", "Friends", "Social", listOf("friends", "social", "hangout", "people", "community"), Icons.Rounded.People),
        HabitIconEntry("family_restroom", "Family", "Social", listOf("family", "kids", "parents", "home"), Icons.Rounded.FamilyRestroom),
        HabitIconEntry("call", "Call Loved Ones", "Social", listOf("phone", "call", "mom", "dad", "friend", "talk"), Icons.Rounded.Call),
        HabitIconEntry("chat", "Message", "Social", listOf("text", "chat", "reach out", "message", "reply"), Icons.AutoMirrored.Rounded.Chat),
        HabitIconEntry("forum", "Networking", "Social", listOf("talk", "discuss", "community", "network"), Icons.Rounded.Forum),
        HabitIconEntry("handshake", "Kindness", "Social", listOf("help", "connect", "deal", "respect"), Icons.Rounded.Handshake),
        HabitIconEntry("child_care", "Parenting", "Social", listOf("baby", "kid", "child", "play"), Icons.Rounded.ChildCare),
        HabitIconEntry("diversity_1", "Connection", "Social", listOf("love", "care", "support", "team"), Icons.Rounded.Diversity1),
        HabitIconEntry("celebration", "Celebrate", "Social", listOf("party", "win", "reward", "fun"), Icons.Rounded.Celebration),
        HabitIconEntry("card_giftcard", "Gratitude", "Social", listOf("gift", "thank", "appreciate", "kind"), Icons.Rounded.CardGiftcard),
        HabitIconEntry("groups", "Team", "Social", listOf("group", "club", "meeting", "team"), Icons.Rounded.Groups),
        HabitIconEntry("thumb_up", "Compliment", "Social", listOf("praise", "good", "encourage", "like"), Icons.Rounded.ThumbUp),
        HabitIconEntry("emoji_people", "Stretch / Wave", "Social", listOf("hello", "greet", "stand", "move"), Icons.Rounded.EmojiPeople),
        HabitIconEntry("support_agent", "Mentoring", "Social", listOf("coach", "help", "support", "mentor"), Icons.Rounded.SupportAgent),

        // --- Nature, Travel & Misc (20) ---
        HabitIconEntry("park", "Outdoors", "Nature", listOf("tree", "park", "outside", "nature", "forest"), Icons.Rounded.Park),
        HabitIconEntry("forest", "Forest", "Nature", listOf("trees", "woods", "nature", "walk"), Icons.Rounded.Forest),
        HabitIconEntry("terrain", "Mountains", "Nature", listOf("mountain", "climb", "outdoor", "peak"), Icons.Rounded.Terrain),
        HabitIconEntry("beach_access", "Beach", "Nature", listOf("beach", "sun", "vacation", "relax"), Icons.Rounded.BeachAccess),
        HabitIconEntry("nights_stay", "Stargaze", "Nature", listOf("night", "stars", "moon", "evening"), Icons.Rounded.NightsStay),
        HabitIconEntry("local_fire_department", "Streak Fire", "Misc", listOf("fire", "flame", "streak", "hot", "burn"), Icons.Rounded.LocalFireDepartment),
        HabitIconEntry("star", "Star", "Misc", listOf("star", "favorite", "top", "goal", "shine"), Icons.Rounded.Star),
        HabitIconEntry("auto_awesome", "Sparkle", "Misc", listOf("sparkle", "magic", "shine", "habit", "special"), Icons.Rounded.AutoAwesome),
        HabitIconEntry("diamond", "Value", "Misc", listOf("gem", "diamond", "rare", "precious"), Icons.Rounded.Diamond),
        HabitIconEntry("emoji_events", "Trophy", "Misc", listOf("trophy", "win", "goal", "champion", "prize"), Icons.Rounded.EmojiEvents),
        HabitIconEntry("military_tech", "Medal", "Misc", listOf("medal", "rank", "discipline", "award"), Icons.Rounded.MilitaryTech),
        HabitIconEntry("explore", "Explore", "Misc", listOf("compass", "adventure", "discover", "travel"), Icons.Rounded.Explore),
        HabitIconEntry("flight", "Travel", "Misc", listOf("plane", "fly", "trip", "travel"), Icons.Rounded.Flight),
        HabitIconEntry("directions_car", "Driving", "Misc", listOf("car", "drive", "commute"), Icons.Rounded.DirectionsCar),
        HabitIconEntry("train", "Commute", "Misc", listOf("train", "transit", "commute"), Icons.Rounded.Train),
        HabitIconEntry("cabin", "Camping", "Misc", listOf("camp", "cabin", "tent", "outdoor"), Icons.Rounded.Cabin),
        HabitIconEntry("umbrella", "Weather", "Misc", listOf("rain", "umbrella", "outside"), Icons.Rounded.Umbrella),
        HabitIconEntry("anchor", "Grounded", "Misc", listOf("anchor", "calm", "steady", "habit"), Icons.Rounded.Anchor),
        HabitIconEntry("key_off", "Unplug", "Misc", listOf("off", "minimal", "disconnect"), Icons.Rounded.KeyOff),
        HabitIconEntry("all_inclusive", "Consistency", "Misc", listOf("infinity", "forever", "loop", "consistent", "daily"), Icons.Rounded.AllInclusive),
    )

    private val byKey: Map<String, HabitIconEntry> = allIcons.associateBy { it.key }

    fun iconForKey(key: String): ImageVector = byKey[key]?.icon ?: Icons.Rounded.CheckCircle

    fun searchIcons(query: String): List<HabitIconEntry> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return allIcons
        return allIcons.filter { entry ->
            entry.label.lowercase().contains(q) ||
                entry.category.lowercase().contains(q) ||
                entry.key.lowercase().contains(q) ||
                entry.keywords.any { it.contains(q) }
        }
    }

    val curatedEmojis: List<EmojiEntry> = listOf(
        // Fitness & Health
        EmojiEntry("🏃", "run jog cardio exercise", "Fitness"),
        EmojiEntry("🏋️", "gym lift weights workout strength", "Fitness"),
        EmojiEntry("🚴", "bike cycle ride cardio", "Fitness"),
        EmojiEntry("🏊", "swim pool water", "Fitness"),
        EmojiEntry("🧘", "yoga meditate zen mindfulness stretch", "Fitness"),
        EmojiEntry("🥾", "hike walk trail mountain", "Fitness"),
        EmojiEntry("💧", "water drink hydrate glasses", "Health"),
        EmojiEntry("😴", "sleep bed rest night", "Health"),
        EmojiEntry("💊", "pills vitamins medicine supplements", "Health"),
        EmojiEntry("🪥", "brush teeth floss dental hygiene", "Health"),
        EmojiEntry("🚿", "shower cold clean wash", "Health"),
        EmojiEntry("🧴", "skincare sunscreen lotion face", "Health"),
        EmojiEntry("☀️", "sun morning sunlight wake", "Health"),
        EmojiEntry("🧠", "brain mind mental focus learn", "Health"),
        EmojiEntry("❤️", "heart love health gratitude", "Health"),
        // Food & Quit
        EmojiEntry("🥗", "salad healthy meal veggie diet", "Nutrition"),
        EmojiEntry("🍎", "apple fruit healthy snack", "Nutrition"),
        EmojiEntry("🍳", "breakfast egg protein cook", "Nutrition"),
        EmojiEntry("☕", "coffee caffeine morning cup", "Nutrition"),
        EmojiEntry("🍵", "tea matcha calm drink", "Nutrition"),
        EmojiEntry("🚭", "no smoking quit cigarette vape", "Quit"),
        EmojiEntry("🍺", "alcohol beer sober quit", "Quit"),
        EmojiEntry("🍬", "sugar candy sweet quit", "Quit"),
        EmojiEntry("📵", "no phone detox offline screen", "Quit"),
        // Productivity & Learning
        EmojiEntry("📚", "read books study library pages", "Learning"),
        EmojiEntry("📖", "book read pages novel", "Learning"),
        EmojiEntry("✍️", "write journal diary notes", "Learning"),
        EmojiEntry("💻", "code laptop work programming", "Productivity"),
        EmojiEntry("🎯", "target goal focus milestone", "Productivity"),
        EmojiEntry("⏰", "alarm wake early morning", "Productivity"),
        EmojiEntry("📝", "plan checklist todo notes", "Productivity"),
        EmojiEntry("🗣️", "language speak practice", "Learning"),
        EmojiEntry("💰", "save money budget finance", "Finance"),
        EmojiEntry("📈", "invest grow stocks progress", "Finance"),
        // Creative, Home & Social
        EmojiEntry("🎨", "art paint draw creative", "Creative"),
        EmojiEntry("🎸", "guitar music practice play", "Creative"),
        EmojiEntry("🎹", "piano music practice", "Creative"),
        EmojiEntry("📷", "photo camera photography", "Creative"),
        EmojiEntry("🧹", "clean tidy chores sweep", "Home"),
        EmojiEntry("🪴", "plant water garden nature", "Home"),
        EmojiEntry("🐶", "dog walk pet care", "Home"),
        EmojiEntry("🐱", "cat pet care", "Home"),
        EmojiEntry("📞", "call family friends mom dad", "Social"),
        EmojiEntry("🙏", "gratitude pray thank", "Mindfulness"),
        EmojiEntry("🔥", "fire streak hot momentum", "Misc"),
        EmojiEntry("⭐", "star favorite goal shine", "Misc"),
        EmojiEntry("🏆", "trophy win champion reward", "Misc"),
        EmojiEntry("✨", "sparkle magic habit clean", "Misc"),
    )

    fun searchEmojis(query: String): List<EmojiEntry> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return curatedEmojis
        return curatedEmojis.filter {
            it.emoji.contains(q) ||
                it.keywords.contains(q) ||
                it.category.lowercase().contains(q)
        }
    }
}
