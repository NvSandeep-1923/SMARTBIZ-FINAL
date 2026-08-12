package com.smartbiz.app.ui.localization

import androidx.compose.runtime.staticCompositionLocalOf

data class SmartBizStrings(
    val languageCode: String = "en",
    // Welcome / Splash
    val exploreYourPotential: String = "Explore Your Potential",
    val empowerBusiness: String = "Empower Your Business",
    val unlockGrowth: String = "Unlock growth, streamline operations, and manage your enterprise effortlessly with our intelligent platform.",
    val login: String = "Login",
    val register: String = "Register",
    
    // Auth
    val email: String = "Email",
    val password: String = "Password",
    val fullName: String = "Full Name",
    val phone: String = "Phone",
    
    // Dashboard
    val dashboard: String = "Dashboard",
    val inventory: String = "Inventory",
    val sales: String = "Sales",
    val reports: String = "Reports",
    val totalRevenue: String = "Total Revenue",
    val totalOrders: String = "Total Orders",
    
    // Generic
    val continueBtn: String = "Continue",
    val cancel: String = "Cancel",
    val save: String = "Save"
)

val EnglishStrings = SmartBizStrings()

val TeluguStrings = SmartBizStrings(
    languageCode = "te",
    exploreYourPotential = "మీ సామర్థ్యాన్ని అన్వేషించండి",
    empowerBusiness = "మీ వ్యాపారాన్ని శక్తివంతం చేయండి",
    unlockGrowth = "మా తెలివైన ప్లాట్‌ఫారమ్‌తో వృద్ధిని అన్‌లాక్ చేయండి, కార్యకలాపాలను క్రమబద్ధీకరించండి మరియు మీ వ్యాపారాన్ని అప్రయత్నంగా నిర్వహించండి.",
    login = "లాగిన్",
    register = "నమోదు",
    email = "ఇమెయిల్",
    password = "పాస్వర్డ్",
    fullName = "పూర్తి పేరు",
    phone = "ఫోన్",
    dashboard = "డాష్‌బోర్డ్",
    inventory = "ఇన్వెంటరీ",
    sales = "అమ్మకాలు",
    reports = "నివేదికలు",
    totalRevenue = "మొత్తం ఆదాయం",
    totalOrders = "మొత్తం ఆర్డర్లు",
    continueBtn = "కొనసాగించు",
    cancel = "రద్దు చేయి",
    save = "సేవ్"
)

val HindiStrings = SmartBizStrings(
    languageCode = "hi",
    exploreYourPotential = "अपनी क्षमता का अन्वेषण करें",
    empowerBusiness = "अपने व्यापार को सशक्त बनाएं",
    unlockGrowth = "हमारे बुद्धिमान प्लेटफॉर्म के साथ विकास को अनलॉक करें, संचालन को सुव्यवस्थित करें और अपने उद्यम का सहजता से प्रबंधन करें।",
    login = "लॉग इन",
    register = "पंजीकरण",
    email = "ईमेल",
    password = "पासवर्ड",
    fullName = "पूरा नाम",
    phone = "फ़ोन",
    dashboard = "डैशबोर्ड",
    inventory = "इन्वेंटरी",
    sales = "बिक्री",
    reports = "रिपोर्ट",
    totalRevenue = "कुल राजस्व",
    totalOrders = "कुल आदेश",
    continueBtn = "जारी रखें",
    cancel = "रद्द करें",
    save = "सहेजें"
)

val TamilStrings = SmartBizStrings(
    languageCode = "ta",
    exploreYourPotential = "உங்கள் திறனை ஆராயுங்கள்",
    empowerBusiness = "உங்கள் வணிகத்தை மேம்படுத்துங்கள்",
    unlockGrowth = "எங்கள் அறிவார்ந்த தளத்தின் மூலம் வளர்ச்சியைத் திறக்கவும், செயல்பாடுகளை நெறிப்படுத்தவும் மற்றும் உங்கள் நிறுவனத்தை சிரமமின்றி நிர்வகிக்கவும்.",
    login = "உள்நுழைய",
    register = "பதிவு",
    email = "மின்னஞ்சல்",
    password = "கடவுச்சொல்",
    fullName = "முழு பெயர்",
    phone = "தொலைபேசி",
    dashboard = "கட்டுப்பாட்டகம்",
    inventory = "பட்டியல்",
    sales = "விற்பனை",
    reports = "அறிக்கைகள்",
    totalRevenue = "மொத்த வருவாய்",
    totalOrders = "மொத்த ஆர்டர்கள்",
    continueBtn = "தொடரவும்",
    cancel = "ரத்துசெய்",
    save = "சேமி"
)

val LocalStrings = staticCompositionLocalOf { EnglishStrings }
