package com.example.i18n

import androidx.compose.ui.unit.LayoutDirection
import java.util.Locale

data class IndianLanguageOption(
    val code: String,
    val englishName: String,
    val nativeName: String,
    val scriptHint: String,
    val isRtl: Boolean = false,
    val speechLocaleTag: String = code
)

data class LocalizedLabels(
    val navHome: String,
    val navAssistant: String,
    val navHub: String,
    val navSettings: String,
    val askPlaceholder: String,
    val quickCommandsTitle: String,
    val remindersTitle: String,
    val floatingCoreTitle: String,
    val speakNow: String,
    val send: String,
    val greeting: String
)

object NuetronLanguages {
    // Preserves all 17 Indian language options
    val all17Languages: List<IndianLanguageOption> = listOf(
        IndianLanguageOption("en-IN", "English", "English", "Latin", false, "en-IN"),
        IndianLanguageOption("kn-IN", "Kannada", "ಕನ್ನಡ", "Kannada", false, "kn-IN"),
        IndianLanguageOption("hi-IN", "Hindi", "हिन्दी", "Devanagari", false, "hi-IN"),
        IndianLanguageOption("ta-IN", "Tamil", "தமிழ்", "Tamil", false, "ta-IN"),
        IndianLanguageOption("te-IN", "Telugu", "తెలుగు", "Telugu", false, "te-IN"),
        IndianLanguageOption("ml-IN", "Malayalam", "മലയാളം", "Malayalam", false, "ml-IN"),
        IndianLanguageOption("mr-IN", "Marathi", "मराठी", "Devanagari", false, "mr-IN"),
        IndianLanguageOption("gu-IN", "Gujarati", "ગુજરાતી", "Gujarati", false, "gu-IN"),
        IndianLanguageOption("bn-IN", "Bengali", "বাংলা", "Bengali", false, "bn-IN"),
        IndianLanguageOption("pa-IN", "Punjabi", "ਪੰਜਾਬੀ", "Gurmukhi", false, "pa-IN"),
        IndianLanguageOption("or-IN", "Odia", "ଓଡ଼ିଆ", "Odia", false, "or-IN"),
        IndianLanguageOption("as-IN", "Assamese", "অসমীয়া", "Bengali-Assamese", false, "as-IN"),
        IndianLanguageOption("ur-IN", "Urdu", "اردو", "Perso-Arabic (RTL)", true, "ur-IN"),
        IndianLanguageOption("kok-IN", "Konkani", "कोंकणी", "Devanagari", false, "kok-IN"),
        IndianLanguageOption("sa-IN", "Sanskrit", "संस्कृतम्", "Devanagari", false, "sa-IN"),
        IndianLanguageOption("mai-IN", "Maithili", "मैथिली", "Devanagari", false, "hi-IN"),
        IndianLanguageOption("ne-IN", "Nepali", "नेपाली", "Devanagari", false, "ne-NP")
    )

    fun byCode(code: String?): IndianLanguageOption =
        all17Languages.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: all17Languages.first()

    fun layoutDirectionFor(code: String?): LayoutDirection =
        if (byCode(code).isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    fun localeFor(code: String?): Locale =
        Locale.forLanguageTag(byCode(code).speechLocaleTag)

    fun detectVoiceLanguageSwitch(utterance: String): IndianLanguageOption? {
        val lower = utterance.lowercase()
        val switchTriggered = listOf("switch", "change", "language", "bhasha", "bashe", "talk in", "speak in", "ಬದಲಾಯಿಸು", "मात", "ಬಾಷೆ", "भाषा", "மொழி", "భాష")
            .any { lower.contains(it) }
        if (!switchTriggered) return null

        return when {
            lower.contains("kannada") || lower.contains("ಕನ್ನಡ") -> byCode("kn-IN")
            lower.contains("hindi") || lower.contains("हिन्दी") || lower.contains("हिंदी") -> byCode("hi-IN")
            lower.contains("tamil") || lower.contains("தமிழ்") -> byCode("ta-IN")
            lower.contains("telugu") || lower.contains("తెలుగు") -> byCode("te-IN")
            lower.contains("malayalam") || lower.contains("മലയാളം") -> byCode("ml-IN")
            lower.contains("marathi") || lower.contains("मराठी") -> byCode("mr-IN")
            lower.contains("gujarati") || lower.contains("ગુજરાતી") -> byCode("gu-IN")
            lower.contains("bengali") || lower.contains("bangla") || lower.contains("বাংলা") -> byCode("bn-IN")
            lower.contains("punjabi") || lower.contains("ਪੰਜਾਬੀ") -> byCode("pa-IN")
            lower.contains("odia") || lower.contains("oriya") || lower.contains("ଓଡ଼ିଆ") -> byCode("or-IN")
            lower.contains("assamese") || lower.contains("অসমীয়া") -> byCode("as-IN")
            lower.contains("urdu") || lower.contains("اردو") -> byCode("ur-IN")
            lower.contains("konkani") || lower.contains("कोंकणी") -> byCode("kok-IN")
            lower.contains("sanskrit") || lower.contains("संस्कृत") -> byCode("sa-IN")
            lower.contains("maithili") || lower.contains("मैथिली") -> byCode("mai-IN")
            lower.contains("nepali") || lower.contains("नेपाली") -> byCode("ne-IN")
            lower.contains("english") -> byCode("en-IN")
            else -> null
        }
    }

    fun labelsFor(code: String, uttaraKannada: Boolean): LocalizedLabels = when (code) {
        "kn-IN" -> LocalizedLabels(
            navHome = "ಹೋಮ್",
            navAssistant = "ನ್ಯೂಟ್ರಾನ್ AI",
            navHub = "ಹಬ್",
            navSettings = "ಸೆಟ್ಟಿಂಗ್ಸ್",
            askPlaceholder = if (uttaraKannada) "ನ್ಯೂಟ್ರಾನ್ ಹತ್ರ ಏನಾದ್ರೂ ಕೇಳಿ (ಉತ್ತರ ಕನ್ನಡ)..." else "ನ್ಯೂಟ್ರಾನ್‌ಗೆ ಏನಾದರೂ ಕೇಳಿ...",
            quickCommandsTitle = "ಧ್ವನಿ ಆಜ್ಞೆಗಳು",
            remindersTitle = "ಜ್ಞಾಪನೆಗಳು",
            floatingCoreTitle = "ನ್ಯೂಟ್ರಾನ್ ಫ್ಲೋಟಿಂಗ್ ಕೋರ್",
            speakNow = "ಮಾತನಾಡಿ",
            send = "ಕಳುಹಿಸಿ",
            greeting = if (uttaraKannada) "ನಮಸ್ಕಾರ! ನ್ಯೂಟ್ರಾನ್ ಸಿದ್ಧ ಐತಿ." else "ನಮಸ್ಕಾರ! ನ್ಯೂಟ್ರಾನ್ ಸಿದ್ಧವಾಗಿದೆ."
        )
        "hi-IN" -> LocalizedLabels(
            navHome = "होम",
            navAssistant = "न्यूट्रॉन AI",
            navHub = "हब",
            navSettings = "सेटिंग्स",
            askPlaceholder = "न्यूट्रॉन से कुछ भी पूछें...",
            quickCommandsTitle = "वॉइस कमांड्स",
            remindersTitle = "रिमाइंडर",
            floatingCoreTitle = "फ्लोटिंग न्यूरल कोर",
            speakNow = "बोलें",
            send = "भेजें",
            greeting = "नमस्ते! NUETRON आपकी सहायता के लिए तैयार है।"
        )
        "ta-IN" -> LocalizedLabels(
            navHome = "முகப்பு",
            navAssistant = "நியூட்ரான் AI",
            navHub = "மையம்",
            navSettings = "அமைப்புகள்",
            askPlaceholder = "நியூட்ரானிடம் எதையும் கேளுங்கள்...",
            quickCommandsTitle = "குரல் கட்டளைகள்",
            remindersTitle = "நினைவூட்டல்கள்",
            floatingCoreTitle = "மிதக்கும் நியூரல் கோர்",
            speakNow = "பேசுங்கள்",
            send = "அனுப்பு",
            greeting = "வணக்கம்! NUETRON உதவத் தயாராக உள்ளது."
        )
        "te-IN" -> LocalizedLabels(
            navHome = "హోమ్",
            navAssistant = "న్యూట్రాన్ AI",
            navHub = "హబ్",
            navSettings = "సెట్టింగ్స్",
            askPlaceholder = "న్యూట్రాన్‌ను ఏదైనా అడగండి...",
            quickCommandsTitle = "వాయిస్ కమాండ్స్",
            remindersTitle = "రిమైండర్లు",
            floatingCoreTitle = "ఫ్లోటింగ్ న్యూరల్ కోర్",
            speakNow = "మాట్లాడండి",
            send = "పంపండి",
            greeting = "నమస్కారం! NUETRON సహాయానికి సిద్ధంగా ఉంది."
        )
        "ml-IN" -> LocalizedLabels(
            navHome = "ഹോം",
            navAssistant = "ന്യൂട്രോൺ AI",
            navHub = "ഹബ്",
            navSettings = "സെറ്റിംഗ്സ്",
            askPlaceholder = "ന്യൂട്രോണിനോട് എന്തും ചോദിക്കൂ...",
            quickCommandsTitle = "വോയിസ് കമാൻഡുകൾ",
            remindersTitle = "ഓർമ്മപ്പെടുത്തലുകൾ",
            floatingCoreTitle = "ഫ്ലോട്ടിംഗ് ന്യൂറൽ കോർ",
            speakNow = "സംസാരിക്കൂ",
            send = "അയയ്ക്കുക",
            greeting = "നമസ്കാരം! NUETRON സഹായിക്കാൻ തയ്യാറാണ്."
        )
        "mr-IN" -> LocalizedLabels(
            navHome = "होम",
            navAssistant = "न्यूट्रॉन AI",
            navHub = "हब",
            navSettings = "सेटिंग्ज",
            askPlaceholder = "न्यूट्रॉनला काहीही विचारा...",
            quickCommandsTitle = "व्हॉइस कमांड्स",
            remindersTitle = "रिमाइंडर्स",
            floatingCoreTitle = "फ्लोटिंग न्यूरल कोर",
            speakNow = "बोला",
            send = "पाठवा",
            greeting = "नमस्कार! NUETRON तुमच्या मदतीसाठी सज्ज आहे."
        )
        "gu-IN" -> LocalizedLabels(
            navHome = "હોમ",
            navAssistant = "ન્યુટ્રોન AI",
            navHub = "હબ",
            navSettings = "સેટિંગ્સ",
            askPlaceholder = "ન્યુટ્રોનને કંઈપણ પૂછો...",
            quickCommandsTitle = "વોઇસ કમાન્ડ્સ",
            remindersTitle = "રિમાઇન્ડર્સ",
            floatingCoreTitle = "ફ્લોટિંગ ન્યુરલ કોર",
            speakNow = "બોલો",
            send = "મોકલો",
            greeting = "નમસ્તે! NUETRON તમારી મદદ માટે તૈયાર છે."
        )
        "bn-IN" -> LocalizedLabels(
            navHome = "হোম",
            navAssistant = "নিউট্রন AI",
            navHub = "হাব",
            navSettings = "সেটিংস",
            askPlaceholder = "নিউট্রনকে যা খুশি জিজ্ঞাসা করুন...",
            quickCommandsTitle = "ভয়েস কমান্ড",
            remindersTitle = "রিমাইন্ডার",
            floatingCoreTitle = "ফ্লোটিং নিউরাল কোর",
            speakNow = "বলুন",
            send = "পাঠান",
            greeting = "নমস্কার! NUETRON আপনার সহায়তার জন্য প্রস্তুত।"
        )
        "pa-IN" -> LocalizedLabels(
            navHome = "ਹੋਮ",
            navAssistant = "ਨਿਊਟ੍ਰੋਨ AI",
            navHub = "ਹੱਬ",
            navSettings = "ਸੈਟਿੰਗਜ਼",
            askPlaceholder = "ਨਿਊਟ੍ਰੋਨ ਨੂੰ ਕੁਝ ਵੀ ਪੁੱਛੋ...",
            quickCommandsTitle = "ਵੌਇਸ ਕਮਾਂਡਾਂ",
            remindersTitle = "ਰਿਮਾਈਂਡਰ",
            floatingCoreTitle = "ਫਲੋਟਿੰਗ ਨਿਊਰਲ ਕੋਰ",
            speakNow = "ਬੋਲੋ",
            send = "ਭੇਜੋ",
            greeting = "ਸਤ ਸ੍ਰੀ ਅਕਾਲ! NUETRON ਤੁਹਾਡੀ ਮਦਦ ਲਈ ਤਿਆਰ ਹੈ।"
        )
        "or-IN" -> LocalizedLabels(
            navHome = "ହୋମ୍",
            navAssistant = "ନ୍ୟୁଟ୍ରନ୍ AI",
            navHub = "ହବ୍",
            navSettings = "ସେଟିଂସ୍",
            askPlaceholder = "ନ୍ୟୁଟ୍ରନକୁ କିଛି ବି ପଚାରନ୍ତୁ...",
            quickCommandsTitle = "ଭଏସ୍ କମାଣ୍ଡ",
            remindersTitle = "ରିମାଇଣ୍ଡର",
            floatingCoreTitle = "ଫ୍ଲୋଟିଂ ନ୍ୟୁରାଲ୍ କୋର୍",
            speakNow = "କୁହନ୍ତୁ",
            send = "ପଠାନ୍ତୁ",
            greeting = "ନମସ୍କାର! NUETRON ଆପଣଙ୍କ ସହାୟତା ପାଇଁ ପ୍ରସ୍ତୁତ ଅଛି।"
        )
        "as-IN" -> LocalizedLabels(
            navHome = "হোম",
            navAssistant = "নিউট্ৰন AI",
            navHub = "হাব",
            navSettings = "ছেটিংছ",
            askPlaceholder = "নিউট্ৰনক যিকোনো প্ৰশ্ন সোধক...",
            quickCommandsTitle = "ভইচ কমাণ্ড",
            remindersTitle = "ৰিমাইণ্ডাৰ",
            floatingCoreTitle = "ফ্লটিং নিউৰেল কোৰ",
            speakNow = "কওক",
            send = "পঠিয়াওক",
            greeting = "নমস্কাৰ! NUETRON আপোনাৰ সহায়ৰ বাবে সাজু।"
        )
        "ur-IN" -> LocalizedLabels(
            navHome = "ہوم",
            navAssistant = "نیوٹرون AI",
            navHub = "حب",
            navSettings = "ترتیبات",
            askPlaceholder = "نیوٹرون سے کچھ بھی پوچھیں...",
            quickCommandsTitle = "وائس کمانڈز",
            remindersTitle = "یاد دہانیاں",
            floatingCoreTitle = "فلوٹنگ نیورل کور",
            speakNow = "بولیں",
            send = "بھیجیں",
            greeting = "سلام! NUETRON آپ کی مدد کے لیے تیار ہے۔"
        )
        "kok-IN" -> LocalizedLabels(
            navHome = "घर",
            navAssistant = "न्यूट्रॉन AI",
            navHub = "हब",
            navSettings = "सेटिंग्ज",
            askPlaceholder = "न्यूट्रॉनाक कितेंय विचारात...",
            quickCommandsTitle = "आवाज आज्ञा",
            remindersTitle = "उगडास",
            floatingCoreTitle = "फ्लोटिंग न्यूरल कोर",
            speakNow = "उलयात",
            send = "धाडात",
            greeting = "नमस्कार! NUETRON तुमचे मदतीक तयार आसा."
        )
        "sa-IN" -> LocalizedLabels(
            navHome = "गृहम्",
            navAssistant = "न्यूट्रॉन् AI",
            navHub = "केन्द्रम्",
            navSettings = "विन्यासः",
            askPlaceholder = "न्यूट्रॉन्-सहायकं किमपि पृच्छतु...",
            quickCommandsTitle = "वाक्-आदेशाः",
            remindersTitle = "स्मारकाणि",
            floatingCoreTitle = "प्लवमान-नाडीकेन्द्रम्",
            speakNow = "वदतु",
            send = "प्रेषयतु",
            greeting = "नमस्ते! NUETRON भवतः साहाय्याय सज्जम् अस्ति।"
        )
        "mai-IN" -> LocalizedLabels(
            navHome = "होम",
            navAssistant = "न्यूट्रॉन AI",
            navHub = "हब",
            navSettings = "सेटिंग्स",
            askPlaceholder = "न्यूट्रॉन सँ किछु पूछू...",
            quickCommandsTitle = "आवाज आदेश",
            remindersTitle = "रिमाइंडर",
            floatingCoreTitle = "फ्लोटिंग न्यूरल कोर",
            speakNow = "बाजू",
            send = "पठाउ",
            greeting = "प्रणाम! NUETRON अहाँक सहायताक लेल तैयार अछि।"
        )
        "ne-IN" -> LocalizedLabels(
            navHome = "होम",
            navAssistant = "न्युट्रोन AI",
            navHub = "हब",
            navSettings = "सेटिङहरू",
            askPlaceholder = "न्युट्रोनलाई जे पनि सोध्नुहोस्...",
            quickCommandsTitle = "आवाज आदेशहरू",
            remindersTitle = "रिमाइन्डरहरू",
            floatingCoreTitle = "फ्लोटिङ न्यूरल कोर",
            speakNow = "बोल्नुहोस्",
            send = "पठाउनुहोस्",
            greeting = "नमस्ते! NUETRON तपाईंको सहयोगको लागि तयार छ।"
        )
        else -> LocalizedLabels(
            navHome = "Command",
            navAssistant = "NUETRON AI",
            navHub = "Ecosystem",
            navSettings = "Settings",
            askPlaceholder = "Ask NUETRON anything...",
            quickCommandsTitle = "Android Voice Commands",
            remindersTitle = "Active Reminders",
            floatingCoreTitle = "Floating Neural Core",
            speakNow = "Speak",
            send = "Send",
            greeting = "Welcome back. NUETRON Neural Core is online."
        )
    }
}
