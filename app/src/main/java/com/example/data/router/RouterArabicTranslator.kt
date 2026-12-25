package com.example.data.router

/**
 * Safe on-device DOM label translator that replaces common English router admin UI labels
 * with Arabic equivalents without altering input values, form names, URLs, or scripts.
 */
object RouterArabicTranslator {

    val glossaryPairs: List<Pair<String, String>> = listOf(
        "Wireless" to "اللاسلكي (الواي فاي)",
        "Wi-Fi Name / SSID" to "اسم الشبكة",
        "Password / Passphrase" to "كلمة المرور",
        "Security / Encryption" to "الحماية والتشفير",
        "Channel" to "القناة",
        "Access Control / MAC Filter" to "حظر الأجهزة",
        "Guest Network" to "شبكة الضيوف",
        "Save / Apply" to "حفظ وتطبيق",
        "Reboot / Restart" to "إعادة التشغيل",
        "Firmware" to "تحديث النظام",
        "Connected Devices" to "الأجهزة المتصلة",
        "DHCP / LAN / WAN" to "إعدادات الشبكة"
    )

    fun buildTranslationScript(): String {
        return """
            (function() {
              const dict = {
                "quick setup": "الإعداد السريع",
                "status": "الحالة",
                "network": "الشبكة",
                "internet": "الإنترنت",
                "internet settings": "إعدادات الإنترنت",
                "wireless": "اللاسلكي (واي فاي)",
                "wireless settings": "إعدادات الواي فاي",
                "wireless security": "أمان الواي فاي",
                "wireless mac filtering": "فلترة الأجهزة (MAC)",
                "wi-fi settings": "إعدادات الواي فاي",
                "wifi settings": "إعدادات الواي فاي",
                "my wi-fi": "شبكتي واي فاي",
                "wlan": "الواي فاي (WLAN)",
                "wlan settings": "إعدادات الواي فاي",
                "basic settings": "الإعدادات الأساسية",
                "advanced": "متقدم",
                "advanced settings": "إعدادات متقدمة",
                "security": "الأمان",
                "firewall": "الجدار الناري",
                "access control": "التحكم بالوصول",
                "mac filtering": "فلترة MAC",
                "mac filter": "حظر الأجهزة (MAC)",
                "parental controls": "الرقابة الأبوية",
                "parental control": "الرقابة الأبوية",
                "guest network": "شبكة الضيوف",
                "guest wi-fi": "واي فاي الضيوف",
                "bandwidth control": "تحديد السرعة",
                "qos": "أولوية السرعة (QoS)",
                "forwarding": "توجيه المنافذ",
                "port forwarding": "توجيه المنافذ",
                "virtual servers": "الخوادم الافتراضية",
                "dhcp": "توزيع العناوين (DHCP)",
                "dhcp server": "خادم DHCP",
                "dhcp settings": "إعدادات DHCP",
                "connected devices": "الأجهزة المتصلة",
                "attached devices": "الأجهزة المتصلة",
                "wireless clients": "أجهزة الواي فاي",
                "client list": "قائمة الأجهزة",
                "device list": "قائمة الأجهزة",
                "device name": "اسم الجهاز",
                "local network": "الشبكة المحلية",
                "system tools": "أدوات النظام",
                "system": "النظام",
                "management": "الإدارة",
                "maintenance": "الصيانة",
                "administration": "الإدارة",
                "firmware upgrade": "تحديث النظام",
                "firmware update": "تحديث النظام",
                "backup & restore": "نسخ احتياطي واستعادة",
                "factory defaults": "ضبط المصنع",
                "factory reset": "إعادة ضبط المصنع",
                "reboot": "إعادة التشغيل",
                "restart": "إعادة التشغيل",
                "log out": "تسجيل الخروج",
                "logout": "تسجيل الخروج",
                "sign out": "تسجيل الخروج",
                "log in": "تسجيل الدخول",
                "login": "تسجيل الدخول",
                "sign in": "تسجيل الدخول",
                "username": "اسم المستخدم",
                "user name": "اسم المستخدم",
                "password": "كلمة المرور",
                "new password": "كلمة المرور الجديدة",
                "confirm password": "تأكيد كلمة المرور",
                "old password": "كلمة المرور الحالية",
                "passphrase": "كلمة مرور الواي فاي",
                "pre-shared key": "كلمة مرور الواي فاي",
                "wpa key": "مفتاح الواي فاي",
                "network name": "اسم الشبكة (SSID)",
                "wireless network name": "اسم شبكة الواي فاي",
                "ssid name": "اسم الشبكة",
                "hide ssid": "إخفاء الشبكة",
                "ssid broadcast": "إظهار اسم الشبكة",
                "channel": "القناة",
                "channel width": "عرض القناة",
                "mode": "الوضع",
                "region": "المنطقة",
                "country": "الدولة",
                "encryption": "التشفير",
                "authentication": "المصادقة",
                "save": "حفظ",
                "apply": "تطبيق",
                "ok": "موافق",
                "cancel": "إلغاء",
                "submit": "إرسال",
                "refresh": "تحديث",
                "enable": "تفعيل",
                "disable": "تعطيل",
                "enabled": "مفعّل",
                "disabled": "معطّل",
                "delete": "حذف",
                "remove": "إزالة",
                "edit": "تعديل",
                "add": "إضافة",
                "add new": "إضافة جديد",
                "block": "حظر",
                "allow": "سماح",
                "next": "التالي",
                "back": "السابق",
                "previous": "السابق",
                "home": "الرئيسية",
                "settings": "الإعدادات",
                "more functions": "وظائف إضافية",
                "diagnostics": "التشخيص",
                "statistics": "الإحصائيات",
                "system log": "سجل النظام",
                "time settings": "إعدادات الوقت",
                "primary dns": "DNS الأساسي",
                "secondary dns": "DNS الثانوي",
                "default gateway": "البوابة الافتراضية",
                "subnet mask": "قناع الشبكة",
                "ip address": "عنوان IP",
                "mac address": "عنوان MAC",
                "wps": "اتصال WPS السريع"
              };

              const skipTags = new Set(["SCRIPT", "STYLE", "NOSCRIPT", "TEXTAREA", "INPUT", "SELECT", "OPTION"]);
              const walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT, null);
              let node;
              let count = 0;
              while ((node = walker.nextNode())) {
                const parent = node.parentElement;
                if (!parent || skipTags.has(parent.tagName)) continue;
                const raw = node.nodeValue;
                if (!raw) continue;
                const trimmed = raw.trim();
                if (!trimmed || trimmed.length > 42) continue;
                const key = trimmed.toLowerCase().replace(/:$/, "");
                const translated = dict[key];
                if (translated) {
                  const hasColon = trimmed.endsWith(":");
                  node.nodeValue = hasColon ? translated + ":" : translated;
                  count++;
                }
              }

              // Translate button input values (type=submit/button) only
              document.querySelectorAll('input[type="submit"], input[type="button"]').forEach(el => {
                const k = (el.value || "").trim().toLowerCase();
                if (dict[k]) { el.value = dict[k]; count++; }
              });

              return count;
            })();
        """.trimIndent()
    }
}
