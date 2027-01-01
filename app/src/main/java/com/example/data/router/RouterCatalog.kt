package com.example.data.router

import com.example.data.model.RouterBrand
import com.example.data.model.RouterGuideStep

object RouterCatalog {

    val commonFallbackIps: List<String> = listOf(
        "192.168.1.1",
        "192.168.0.1",
        "192.168.8.1",
        "192.168.3.1",
        "192.168.100.1",
        "192.168.31.1",
        "192.168.50.1",
        "192.168.88.1",
        "192.168.2.1",
        "192.168.10.1",
        "10.0.0.1",
        "10.0.0.138"
    )

    val brands: List<RouterBrand> = listOf(
        RouterBrand(
            id = "tplink",
            name = "TP-Link",
            nameAr = "تي بي لينك",
            defaultIps = listOf("192.168.0.1", "192.168.1.1", "tplinkwifi.net", "tplinkmodem.net"),
            defaultUsernames = listOf("admin"),
            defaultPasswords = listOf("admin", "كلمة المرور المسجلة أسفل الراوتر"),
            badgeColorHex = 0xFF00B4D8,
            descriptionAr = "الأكثر انتشاراً في المنازل والمكاتب (Archer / WR840N / TD-W8961N / Deco).",
            guides = listOf(
                RouterGuideStep(
                    id = "login",
                    titleAr = "الدخول إلى صفحة الإعدادات",
                    summaryAr = "افتح لوحة تحكم تي بي لينك عبر عنوان البوابة.",
                    stepsAr = listOf(
                        "اتصل بشبكة الواي فاي الخاصة بالراوتر.",
                        "اضغط «فتح صفحة الراوتر» وجرّب 192.168.0.1 أو 192.168.1.1.",
                        "في الطرازات القديمة ستظهر نافذة دخول عربية (أدخل admin / admin)."
                    ),
                    tipAr = "إذا تغيّر العنوان، استخدم زر الفحص التلقائي أعلى الشاشة."
                ),
                RouterGuideStep(
                    id = "wifi",
                    titleAr = "تغيير اسم الواي فاي وكلمة المرور",
                    summaryAr = "عدّل SSID ومفتاح الحماية بأسلوب WPA2/WPA3.",
                    stepsAr = listOf(
                        "من القائمة الجانبية اختر Wireless أو اللاسلكي.",
                        "غيّر Wireless Network Name إلى الاسم المطلوب.",
                        "اختر Wireless Security ثم WPA2-PSK (AES) وأدخل كلمة مرور قوية.",
                        "اضغط Save ثم أعد الاتصال بالشبكة الجديدة."
                    )
                ),
                RouterGuideStep(
                    id = "hide",
                    titleAr = "إخفاء الشبكة وفلترة الأجهزة",
                    summaryAr = "حماية إضافية ضد المتطفلين وتحديد الأجهزة المسموح بها.",
                    stepsAr = listOf(
                        "في قسم Wireless Settings أوقف Enable SSID Broadcast لإخفاء الاسم.",
                        "لحظر جهاز معيّن، اذهب إلى Security ثم Access Control أو Wireless MAC Filtering.",
                        "أضف عنوان MAC للجهاز المراد حظره أو فعّل القائمة البيضاء (Allow)."
                    )
                ),
                RouterGuideStep(
                    id = "channel",
                    titleAr = "ضبط القناة وتحسين السرعة",
                    summaryAr = "اختر قناة خالية من التشويش لنطاق 2.4GHz و5GHz.",
                    stepsAr = listOf(
                        "في Wireless غيّر Channel من Auto إلى 1 أو 6 أو 11 لنطاق 2.4GHz.",
                        "اضبط Channel Width على 20MHz لتقليل التداخل في الأماكن المزدحمة.",
                        "لنطاق 5GHz استخدم القنوات 36 أو 40 أو 149 لأعلى ثبات."
                    )
                )
            )
        ),
        RouterBrand(
            id = "huawei",
            name = "Huawei",
            nameAr = "هواوي",
            defaultIps = listOf("192.168.3.1", "192.168.8.1", "192.168.100.1", "192.168.1.1"),
            defaultUsernames = listOf("admin", "telecomadmin", "root"),
            defaultPasswords = listOf("admin", "admintelecom", "adminHW", "الملصق أسفل الراوتر"),
            badgeColorHex = 0xFFE63946,
            descriptionAr = "راوترات الألياف البصرية (HG8245/HG8145/EG8141) وراوترات 4G/5G CPE.",
            guides = listOf(
                RouterGuideStep(
                    id = "login",
                    titleAr = "تسجيل الدخول لراوتر هواوي",
                    summaryAr = "الدخول السريع لصفحة إدارة الألياف أو شريحة 4G/5G.",
                    stepsAr = listOf(
                        "لراوترات 4G/5G جرّب 192.168.8.1 أو 192.168.3.1.",
                        "لراوترات الألياف البصرية غالباً ما يكون العنوان 192.168.100.1 أو 192.168.1.1.",
                        "أدخل البيانات المكتوبة على الملصق الخلفي أو admin / admin."
                    )
                ),
                RouterGuideStep(
                    id = "wifi",
                    titleAr = "إعدادات الواي فاي وتقسيم التردد",
                    summaryAr = "تعديل الاسم وكلمة السر وفصل 2.4GHz عن 5GHz.",
                    stepsAr = listOf(
                        "ادخل إلى My Wi-Fi أو WLAN من الشريط العلوي.",
                        "أوقف خيار Prioritize 5 GHz إذا أردت ظهور شبكتين منفصلتين.",
                        "غيّر اسم الشبكة وكلمة المرور واختر WPA2-PSK أو WPA3.",
                        "اضغط Save لتطبيق التغييرات."
                    )
                ),
                RouterGuideStep(
                    id = "dns",
                    titleAr = "تسريع التصفح عبر تغيير DNS",
                    summaryAr = "استخدم Cloudflare أو Google DNS لاستجابة أسرع.",
                    stepsAr = listOf(
                        "انتقل إلى More Functions ثم Network Settings أو DHCP Server.",
                        "أدخل Primary DNS: 1.1.1.1 و Secondary DNS: 8.8.8.8.",
                        "احفظ الإعدادات ثم أعد تشغيل الراوتر."
                    )
                ),
                RouterGuideStep(
                    id = "guest",
                    titleAr = "تفعيل شبكة الضيوف والأمان",
                    summaryAr = "اعزل أجهزة الزوار عن شبكتك الرئيسية.",
                    stepsAr = listOf(
                        "من More Functions اختر Wi-Fi Settings ثم Guest Wi-Fi.",
                        "فعّل الشبكة وحدد مدة صلاحيتها أو حد السرعة إن كان مدعوماً."
                    )
                )
            )
        ),
        RouterBrand(
            id = "zte",
            name = "ZTE",
            nameAr = "زد تي إي",
            defaultIps = listOf("192.168.1.1", "192.168.0.1", "192.168.1.254"),
            defaultUsernames = listOf("admin", "user"),
            defaultPasswords = listOf("admin", "user", "كلمة السر أسفل الراوتر"),
            badgeColorHex = 0xFF3A86FF,
            descriptionAr = "شائع جداً في راوترات DSL وVDSL وشركات الاتصالات العربية (ZXHN H168N / H108N / F670L).",
            guides = listOf(
                RouterGuideStep(
                    id = "login",
                    titleAr = "الدخول إلى لوحة ZTE",
                    summaryAr = "الوصول لإعدادات ZXHN بسهولة.",
                    stepsAr = listOf(
                        "افتح 192.168.1.1 عبر المتصفح المدمج.",
                        "أدخل اسم المستخدم admin وكلمة المرور من الملصق الخلفي.",
                        "فعّل زر «تعريب» أعلى المتصفح لتحويل القوائم الإنجليزية إلى العربية."
                    )
                ),
                RouterGuideStep(
                    id = "wifi",
                    titleAr = "تغيير كلمة السر واسم الشبكة",
                    summaryAr = "ضبط الأمان ومنع الاختراق.",
                    stepsAr = listOf(
                        "اختر Local Network ثم WLAN ثم WLAN SSID Configuration.",
                        "عدّل SSID Name واختر Encryption Type: WPA2-PSK-AES.",
                        "أدخل WPA Passphrase الجديدة واضغط Apply."
                    )
                ),
                RouterGuideStep(
                    id = "block",
                    titleAr = "حظر الأجهزة وتحديد عدد المتصلين",
                    summaryAr = "اضبط Maximum Clients لحماية سرعة الإنترنت.",
                    stepsAr = listOf(
                        "داخل إعدادات WLAN SSID قلل Maximum Clients إلى عدد أجهزتك الفعلي.",
                        "لحظر أجهزة معيّنة انتقل إلى WLAN ثم Access Control - Mode واختر Block."
                    )
                )
            )
        ),
        RouterBrand(
            id = "tenda",
            name = "Tenda",
            nameAr = "تيندا",
            defaultIps = listOf("192.168.0.1", "192.168.1.1", "tendawifi.com"),
            defaultUsernames = listOf("admin", "بدون اسم مستخدم"),
            defaultPasswords = listOf("admin", "كلمة السر التي أنشأتها عند التثبيت"),
            badgeColorHex = 0xFFFF6B35,
            descriptionAr = "واجهة بسيطة وسهلة لضبط الواي فاي وتحديد السرعات وحظر المتصلين.",
            guides = listOf(
                RouterGuideStep(
                    id = "wifi",
                    titleAr = "تعديل الواي فاي وتحديد السرعة",
                    summaryAr = "تغيير الاسم والرمز والتحكم في استهلاك كل جهاز.",
                    stepsAr = listOf(
                        "ادخل إلى 192.168.0.1 أو tendawifi.com.",
                        "اختر Wireless Settings لتغيير الاسم وكلمة المرور.",
                        "لتحديد سرعة كل جهاز انتقل إلى Bandwidth Control وعدّل الحد الأقصى."
                    )
                ),
                RouterGuideStep(
                    id = "block",
                    titleAr = "طرد وحظر الأجهزة المتطفلة",
                    summaryAr = "تحكم فوري في الأجهزة المتصلة.",
                    stepsAr = listOf(
                        "افتح قائمة Attached Devices.",
                        "أوقف زر الاتصال أو أضف الجهاز إلى القائمة السوداء Blacklist."
                    )
                )
            )
        ),
        RouterBrand(
            id = "dlink",
            name = "D-Link",
            nameAr = "دي لينك",
            defaultIps = listOf("192.168.0.1", "192.168.1.1", "dlinkrouter.local"),
            defaultUsernames = listOf("admin"),
            defaultPasswords = listOf("فارغة (اتركها بدون كتابة)", "admin", "الملصق الخلفي"),
            badgeColorHex = 0xFF0096C7,
            descriptionAr = "أجهزة موثوقة للمنازل مع خيارات متقدمة لتوزيع القنوات وحماية الجدار الناري.",
            guides = listOf(
                RouterGuideStep(
                    id = "wifi",
                    titleAr = "ضبط الشبكة اللاسلكية",
                    summaryAr = "تغيير اسم الواي فاي والرمز السري.",
                    stepsAr = listOf(
                        "انتقل إلى Settings ثم Wireless.",
                        "غيّر Wi-Fi Name (SSID) وكلمة المرور.",
                        "اضغط Save وانتظر إعادة تشغيل البث."
                    )
                ),
                RouterGuideStep(
                    id = "qos",
                    titleAr = "تحسين الألعاب وتقليل البينغ",
                    summaryAr = "تفعيل أولوية الأجهزة (QoS).",
                    stepsAr = listOf(
                        "من قائمة Features اختر QoS Engine.",
                        "أعطِ أولوية High لجهاز الألعاب أو العمل عن بُعد."
                    )
                )
            )
        ),
        RouterBrand(
            id = "xiaomi",
            name = "Xiaomi / Mi",
            nameAr = "شاومي",
            defaultIps = listOf("192.168.31.1", "miwifi.com"),
            defaultUsernames = listOf("admin"),
            defaultPasswords = listOf("كلمة مرور الإدارة الخاصة بك"),
            badgeColorHex = 0xFFFF8800,
            descriptionAr = "راوترات عصرية عالية الأداء مثل AX3000 وAX3600 وRouter 4A بتصميم نظيف وسهل.",
            guides = listOf(
                RouterGuideStep(
                    id = "login",
                    titleAr = "الدخول لإعدادات شاومي",
                    summaryAr = "عبر العنوان 192.168.31.1 أو miwifi.com.",
                    stepsAr = listOf(
                        "اضغط فتح صفحة الراوتر واستخدم 192.168.31.1.",
                        "أدخل كلمة مرور الإدارة التي أعددتها مسبقاً (غالباً مطابقة لرمز الواي فاي إذا لم تُغيّر)."
                    )
                ),
                RouterGuideStep(
                    id = "wifi",
                    titleAr = "تحسين Wi-Fi 6 والشبكة المزدوجة",
                    summaryAr = "فعّل Wi-Fi 6 واضبط قوة الإشارة.",
                    stepsAr = listOf(
                        "ادخل إلى Settings ثم Wi-Fi Settings.",
                        "يمكنك اختيار Signal Strength على High/Wall-penetration لتحسين التغطية."
                    )
                )
            )
        ),
        RouterBrand(
            id = "netgear",
            name = "Netgear",
            nameAr = "نت قير",
            defaultIps = listOf("192.168.1.1", "192.168.0.1", "routerlogin.net"),
            defaultUsernames = listOf("admin"),
            defaultPasswords = listOf("password", "الملصق الخلفي"),
            badgeColorHex = 0xFF7B2CBF,
            descriptionAr = "راوترات قوية ومشهورة بسلسلة Nighthawk وأنظمة Mesh (Orbi).",
            guides = listOf(
                RouterGuideStep(
                    id = "wifi",
                    titleAr = "تعديل إعدادات الواي فاي",
                    summaryAr = "الوصول السريع عبر routerlogin.net.",
                    stepsAr = listOf(
                        "افتح 192.168.1.1 أو routerlogin.net.",
                        "اختر Wireless ثم غيّر Name (SSID) وPassphrase.",
                        "اضغط Apply لحفظ التعديلات."
                    )
                )
            )
        ),
        RouterBrand(
            id = "asus",
            name = "ASUS",
            nameAr = "أسوس",
            defaultIps = listOf("192.168.50.1", "192.168.1.1", "router.asus.com"),
            defaultUsernames = listOf("admin"),
            defaultPasswords = listOf("admin", "كلمة المرور المخصصة"),
            badgeColorHex = 0xFF10E588,
            descriptionAr = "الخيار المفضل لعشاق الألعاب والشبكات الاحترافية بواجهة AsusWRT.",
            guides = listOf(
                RouterGuideStep(
                    id = "wifi",
                    titleAr = "إعداد الواي فاي وAiProtection",
                    summaryAr = "أمان متقدم وجودة اتصال ممتازة.",
                    stepsAr = listOf(
                        "افتح 192.168.50.1 واختر Wireless من القائمة.",
                        "عدّل SSID ومفتاح WPA2/WPA3-Personal.",
                        "فعّل Adaptive QoS للألعاب ومكالمات الفيديو."
                    )
                )
            )
        ),
        RouterBrand(
            id = "mikrotik",
            name = "MikroTik",
            nameAr = "مايكروتك",
            defaultIps = listOf("192.168.88.1", "192.168.1.1"),
            defaultUsernames = listOf("admin"),
            defaultPasswords = listOf("فارغة أو من الملصق"),
            badgeColorHex = 0xFF4CC9F0,
            descriptionAr = "أنظمة RouterOS الاحترافية للمكاتب والشبكات المحلية ومزودي الخدمة.",
            guides = listOf(
                RouterGuideStep(
                    id = "login",
                    titleAr = "الدخول عبر WebFig",
                    summaryAr = "إدارة مايكروتك عبر المتصفح على 192.168.88.1.",
                    stepsAr = listOf(
                        "افتح العنوان 192.168.88.1 عبر المتصفح المدمج.",
                        "سجّل الدخول ثم اختر Quick Set للضبط السريع."
                    ),
                    tipAr = "احرص دائماً على تغيير كلمة مرور admin الافتراضية وتعطيل المنافذ غير المستخدمة."
                )
            )
        ),
        RouterBrand(
            id = "linksys",
            name = "Linksys",
            nameAr = "لينكسيس",
            defaultIps = listOf("192.168.1.1", "linksyssmartwifi.com"),
            defaultUsernames = listOf("admin", "فارغة"),
            defaultPasswords = listOf("admin", "الملصق الخلفي"),
            badgeColorHex = 0xFF2EC4B6,
            descriptionAr = "معروف باستقراره العالي وسهولة ضبط شبكات Velop Mesh.",
            guides = listOf(
                RouterGuideStep(
                    id = "wifi",
                    titleAr = "تعديل اسم الشبكة والحماية",
                    summaryAr = "إدارة الواي فاي بسهولة.",
                    stepsAr = listOf(
                        "انتقل إلى Wi-Fi Settings من القائمة الجانبية.",
                        "غيّر الاسم وكلمة المرور واضغط Apply."
                    )
                )
            )
        ),
        RouterBrand(
            id = "mercusys",
            name = "Mercusys",
            nameAr = "ميركوسيس",
            defaultIps = listOf("192.168.1.1", "mwlogin.net"),
            defaultUsernames = listOf("admin"),
            defaultPasswords = listOf("admin", "كلمة المرور التي أنشأتها"),
            badgeColorHex = 0xFFFFB547,
            descriptionAr = "خيار اقتصادي شائع بواجهة مشابهة لأجهزة TP-Link الحديثة.",
            guides = listOf(
                RouterGuideStep(
                    id = "wifi",
                    titleAr = "تغيير الإعدادات الأساسية",
                    summaryAr = "ضبط اسم الواي فاي وكلمة المرور.",
                    stepsAr = listOf(
                        "افتح 192.168.1.1 أو mwlogin.net.",
                        "اذهب إلى Wireless لتحديث الاسم والرمز السري.",
                        "اضغط Save لتفعيل الإعدادات."
                    )
                )
            )
        ),
        RouterBrand(
            id = "cudy",
            name = "Cudy",
            nameAr = "كودي",
            defaultIps = listOf("192.168.10.1", "192.168.1.1", "cudy.net"),
            defaultUsernames = listOf("admin"),
            defaultPasswords = listOf("admin", "كلمة المرور المنشأة عند الإعداد"),
            badgeColorHex = 0xFF56CFE1,
            descriptionAr = "منتشرة بقوة في راوترات Wi-Fi 6 وشرائح 4G/5G.",
            guides = listOf(
                RouterGuideStep(
                    id = "wifi",
                    titleAr = "إعداد الواي فاي وVPN",
                    summaryAr = "تعديل الشبكة بسرعة عبر 192.168.10.1.",
                    stepsAr = listOf(
                        "افتح 192.168.10.1 أو cudy.net وسجّل الدخول.",
                        "من General Settings عدّل اسم الشبكة وكلمة المرور ثم Save & Apply."
                    )
                )
            )
        ),
        RouterBrand(
            id = "totolink",
            name = "TOTOLINK",
            nameAr = "توتولينك",
            defaultIps = listOf("192.168.0.1", "192.168.1.1", "itotolink.net"),
            defaultUsernames = listOf("admin"),
            defaultPasswords = listOf("admin"),
            badgeColorHex = 0xFF48CAE4,
            descriptionAr = "مشهورة في راوترات ومقويات الشبكة المنزلية والمكتبية.",
            guides = listOf(
                RouterGuideStep(
                    id = "wifi",
                    titleAr = "تعديل الواي فاي والحماية",
                    summaryAr = "الدخول عبر 192.168.0.1 أو itotolink.net.",
                    stepsAr = listOf(
                        "سجّل الدخول بـ admin / admin.",
                        "انتقل إلى Wireless ثم Basic Settings لتغيير الاسم وكلمة السر."
                    )
                )
            )
        ),
        RouterBrand(
            id = "nokia",
            name = "Nokia / Alcatel",
            nameAr = "نوكيا / ألكاتيل",
            defaultIps = listOf("192.168.1.1", "192.168.1.254", "192.168.8.1"),
            defaultUsernames = listOf("admin", "AdminGPON"),
            defaultPasswords = listOf("ALC#FGU", "الملصق أسفل الراوتر"),
            badgeColorHex = 0xFF4361EE,
            descriptionAr = "راوترات الألياف البصرية الحديثة المستخدمة لدى العديد من شركات الاتصالات.",
            guides = listOf(
                RouterGuideStep(
                    id = "login",
                    titleAr = "الدخول لراوتر نوكيا",
                    summaryAr = "استخدم بيانات الملصق أسفل الراوتر.",
                    stepsAr = listOf(
                        "افتح 192.168.1.1 أو 192.168.1.254.",
                        "أدخل اسم المستخدم وكلمة المرور المطبوعين على الجهاز."
                    )
                )
            )
        ),
        RouterBrand(
            id = "ubiquiti",
            name = "Ubiquiti / UniFi",
            nameAr = "يوبيكويتي (نانوستيشن)",
            defaultIps = listOf("192.168.1.20", "192.168.1.1", "192.168.0.1"),
            defaultUsernames = listOf("ubnt"),
            defaultPasswords = listOf("ubnt"),
            badgeColorHex = 0xFF38BDF8,
            descriptionAr = "أجهزة البث والاستقبال (NanoStation / LiteBeam / AirOS / EdgeOS).",
            guides = listOf(
                RouterGuideStep(
                    id = "login",
                    titleAr = "الدخول إلى لوحة AirOS",
                    summaryAr = "العنوان الافتراضي 192.168.1.20 أو البوابة النشطة.",
                    stepsAr = listOf(
                        "افتح 192.168.1.20 أو العنوان المخصص للجهاز.",
                        "إذا ظهر تنبيه شهادة HTTPS اضغط «متابعة إلى الراوتر».",
                        "أدخل بيانات الدخول الافتراضية ubnt / ubnt أو بياناتك المخصصة."
                    )
                )
            )
        ),
        RouterBrand(
            id = "fiberhome",
            name = "FiberHome",
            nameAr = "فايبر هوم",
            defaultIps = listOf("192.168.1.1"),
            defaultUsernames = listOf("admin", "user"),
            defaultPasswords = listOf("admin", "user", "الملصق الخلفي"),
            badgeColorHex = 0xFF90E0EF,
            descriptionAr = "شائع في تمديدات الألياف الضوئية (FTTH) بالمنازل والشركات.",
            guides = listOf(
                RouterGuideStep(
                    id = "wifi",
                    titleAr = "تعديل شبكة الواي فاي",
                    summaryAr = "الوصول لإعدادات WLAN.",
                    stepsAr = listOf(
                        "افتح 192.168.1.1 وأدخل بيانات الدخول أسفل الجهاز.",
                        "انتقل إلى Network ثم WLAN Settings لتعديل الاسم والرمز."
                    )
                )
            )
        ),
        RouterBrand(
            id = "moto-link",
            name = "MOTO-LINK",
            nameAr = "موتو لينك",
            defaultIps = listOf("192.168.1.1"),
            defaultUsernames = emptyList(),
            defaultPasswords = emptyList(),
            badgeColorHex = 0xFF20BFA9,
            descriptionAr = "راوتر 4G/3G Triple Smart Wireless-N Router، الموديل ML001. لم يتم تأكيد عنوان إدارة أو بيانات دخول افتراضية لهذا الطراز.",
            guides = listOf(
                RouterGuideStep(
                    id = "login",
                    titleAr = "فتح إعدادات MOTO-LINK ML001",
                    summaryAr = "استخدم عنوان البوابة الفعلي للشبكة بدلاً من افتراض عنوان شائع.",
                    stepsAr = listOf(
                        "اتصل بشبكة Wi-Fi الصادرة من راوتر MOTO-LINK ML001.",
                        "عنوان صفحة الإدارة لهذا الموديل حسب تأكيد المستخدم هو 192.168.1.1؛ يجب أن يكون الهاتف متصلاً بشبكة الراوتر نفسها عند فتحه.",
                        "إذا لم تفتح الصفحة، تحقق أولاً من اتصال الهاتف بشبكة MOTO-LINK ومن أن عنوان البوابة في تفاصيل Wi-Fi هو 192.168.1.1.",
                        "أدخل اسم المستخدم وكلمة المرور المطبوعين على ملصق الراوتر أو اللذين سبق أن ضبطتهما."
                    ),
                    tipAr = "لم نضع عنوان IP أو اسم مستخدم أو كلمة مرور افتراضية غير مؤكدة لهذا الموديل."
                )
            )
        ),
        RouterBrand(
            id = "isp",
            name = "ISP Routers",
            nameAr = "راوترات شركات الاتصالات",
            defaultIps = listOf("192.168.1.1", "192.168.100.1", "192.168.8.1", "192.168.0.1", "10.0.0.1"),
            defaultUsernames = listOf("admin", "user", "telecomadmin"),
            defaultPasswords = listOf("الرمز المدون على الملصق أسفل الراوتر"),
            badgeColorHex = 0xFFFF5C72,
            descriptionAr = "دليل موحّد لراوترات STC وMobily وZain وWE وOrange وOoredoo وسيرياتيل وMTN وأغلب المزودين.",
            guides = listOf(
                RouterGuideStep(
                    id = "sticker",
                    titleAr = "أين أجد بيانات الدخول؟",
                    summaryAr = "قراءة الملصق الخلفي بدقة.",
                    stepsAr = listOf(
                        "اقلب الراوتر وابحث عن Default Access أو IP Address.",
                        "تحقق من Username و Password المطبوعين مباشرةً على الملصق.",
                        "إذا لم يعمل الرمز بعد تعديل سابق، يمكنك إعادة ضبط المصنع عبر زر Reset لمدة 10 ثوانٍ."
                    ),
                    tipAr = "انتبه: إعادة ضبط المصنع قد تمسح إعدادات الإنترنت (PPPoE) وتحتاج بيانات مزود الخدمة."
                ),
                RouterGuideStep(
                    id = "secure",
                    titleAr = "قائمة التحقق لتأمين شبكتك",
                    summaryAr = "خطوات أساسية لحماية الواي فاي من الاختراق.",
                    stepsAr = listOf(
                        "عطّل ميزة WPS لأنها ثغرة شائعة لتخمين الرمز.",
                        "استخدم تشفير WPA2-PSK (AES) أو WPA3 فقط.",
                        "اجعل كلمة مرور الراوتر مختلفة عن كلمة مرور الواي فاي.",
                        "حدّث البرنامج الثابت (Firmware) دورياً."
                    )
                )
            )
        )
        ,
        RouterBrand(
            id = "moto-link",
            name = "MOTO-LINK",
            nameAr = "موتو لينك",
            defaultIps = listOf("192.168.1.1"),
            defaultUsernames = listOf("admin"),
            defaultPasswords = listOf("راجع الملصق أسفل الراوتر"),
            badgeColorHex = 0xFF2E9D62,
            descriptionAr = "راوتر ML001 ‏4G/3G Triple Smart Wireless-N Router. عنوان الإدارة الافتراضي المذكور لهذا الطراز: 192.168.1.1.",
            guides = emptyList()
        )
    )

    fun findById(id: String): RouterBrand? = brands.firstOrNull { it.id == id }
}
