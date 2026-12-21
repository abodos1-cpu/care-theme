package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.CockpitDestination
import com.example.ui.screens.SettingsMainTab

@Immutable
data class InteractiveTourStep(
    val id: String,
    val destination: CockpitDestination,
    val settingsMainTab: SettingsMainTab? = null,
    val badgeAr: String,
    val titleAr: String,
    val summaryAr: String,
    val bulletsAr: List<String>,
    val proTipAr: String,
    val icon: ImageVector
)

@Immutable
data class ContextualTabHelpInfo(
    val id: String,
    val badgeAr: String,
    val titleAr: String,
    val summaryAr: String,
    val highlightsAr: List<String>,
    val proTipAr: String,
    val icon: ImageVector
)

@Immutable
data class QuickGestureTip(
    val titleAr: String,
    val descriptionAr: String,
    val icon: ImageVector
)

object InteractiveAppGuideCatalog {
    const val MAX_AUTO_PROMPT_SPEED_KMH = 15

    fun shouldAutoPromptOnboarding(
        onboardingTourCompleted: Boolean,
        speedKmh: Int,
        alreadyEvaluatedThisLaunch: Boolean
    ): Boolean {
        if (onboardingTourCompleted || alreadyEvaluatedThisLaunch) return false
        return speedKmh < MAX_AUTO_PROMPT_SPEED_KMH
    }

    val tourSteps: List<InteractiveTourStep> = listOf(
        InteractiveTourStep(
            id = "tour_home_dashboard",
            destination = CockpitDestination.COCKPIT,
            badgeAr = "الشاشة الرئيسية",
            titleAr = "لوحة القيادة الحية والشريط العلوي",
            summaryAr = "كل ما تحتاجه أمامك بنظرة واحدة: سرعة GPS الحقيقية، مجسم السيارة ثلاثي الأبعاد، الطقس، أوقات الصلاة، وعداد الرحلة.",
            bulletsAr = listOf(
                "الشريط العلوي يعرض الساعة، البوصلة، حالة الشبكة والبلوتوث وOBD2، وزر الخريطة المصغرة العائمة.",
                "اضغط على عداد السرعة في أي وقت لتغيير تصميمه وحجمه الفوري حسب رغبتك.",
                "اسحب مجسم السيارة بإصبعك لتدويره بزاوية 360 درجة."
            ),
            proTipAr = "اضغط مطوّلاً 5 ثوانٍ على شعار السيارة أعلى اليسار لتغيير نوع وموديل سيارتك.",
            icon = Icons.Rounded.Home
        ),
        InteractiveTourStep(
            id = "tour_home_gestures",
            destination = CockpitDestination.COCKPIT,
            badgeAr = "أسرار التحكم",
            titleAr = "رتّب شاشتك بحرية عبر الضغط المطوّل",
            summaryAr = "يمكنك تخصيص مواقع وأحجام كل الأدوات على الشاشة الرئيسية لتناسب مقاس شاشة سيارتك تماماً.",
            bulletsAr = listOf(
                "اضغط ضغطة مطوّلة على أي أداة في المنتصف لتفعيل وضع التعديل، ثم اسحبها للمكان الذي يناسبك.",
                "استخدم أزرار (+) و(-) أو القرص بإصبعين لتكبير وتصغير العداد أو المجسم أو الطقس.",
                "اضغط على أيقونة «ترتيب الواجهة» في الشريط العلوي لإظهار أو إخفاء أي عنصر أو استعادة الافتراضي."
            ),
            proTipAr = "يمكنك أيضاً ترتيب أيقونات الشريط السفلي وإضافة اختصارات لتطبيقاتك المفضلة.",
            icon = Icons.Rounded.TouchApp
        ),
        InteractiveTourStep(
            id = "tour_road_hazards",
            destination = CockpitDestination.COCKPIT,
            badgeAr = "بدون إنترنت",
            titleAr = "نقاط التحذير الشخصية على الطريق",
            summaryAr = "احفظ مطبات حارتك، الحفر المخفية، وكاميرات ساهر بضغطة واحدة ليعود التطبيق وينبّهك قبل الوصول تلقائياً بدون نت.",
            bulletsAr = listOf(
                "اضغط زر المثلث التحذيري لحفظ موقعك فوراً واختيار النوع خلال 5 ثوانٍ (مطب، حفرة، ساهر، خطر).",
                "يعوّض التطبيق زمن رد فعلك تلقائياً ويحفظ النقطة خلف موقعك بمسافة دقيقة ويهمل الاتجاه المعاكس.",
                "عند الاقتراب يظهر عدّاد مسافة تنازلي مباشر مع تنبيه صوتي واضح وزر «تم الإصلاح» لحذفها."
            ),
            proTipAr = "يمكنك إدارة النقاط أو مشاركتها وتبادلها كملف جاهز من الإعدادات › التنبيهات والنظام.",
            icon = Icons.Rounded.Warning
        ),
        InteractiveTourStep(
            id = "tour_apps",
            destination = CockpitDestination.APPS,
            badgeAr = "تبويب التطبيقات",
            titleAr = "جميع تطبيقات الشاشة في مكان واحد",
            summaryAr = "وصول سريع ومرتب لكل التطبيقات المثبّتة على شاشة سيارتك مع بحث فوري وتصنيف واضح.",
            bulletsAr = listOf(
                "شغّل اليوتيوب، خرائط جوجل، واتساب أو أي تطبيق آخر بضغطة واحدة كبيرة ومريحة.",
                "استخدم البحث السريع للوصول لأي تطبيق في ثوانٍ بدون تمرير طويل.",
                "يمكنك تثبيت تطبيقاتك اليومية كاختصارات مباشرة داخل الشريط السفلي."
            ),
            proTipAr = "يمكنك تعيين هذا التطبيق كـ «لانشر افتراضي» للشاشة من الإعدادات › اللانشر والتحديثات.",
            icon = Icons.Rounded.Apps
        ),
        InteractiveTourStep(
            id = "tour_navigation",
            destination = CockpitDestination.NAVIGATION,
            badgeAr = "تبويب الخرائط",
            titleAr = "الخريطة الحية ونقاط التحذير والملاحة",
            summaryAr = "تابع موقعك المباشر وسرعتك ونقاط التحذير المحفوظة، أو افتح تطبيق الملاحة المفضّل لديك بضغطة واحدة.",
            bulletsAr = listOf(
                "تعرض الخريطة الحية نقاط التحذير الشخصية (مطب، حفرة، ساهر، تغريز، إبل) كأيقونات واضحة فوق الطريق.",
                "اختر تطبيق الملاحة المفضل لديك (خرائط جوجل، Waze، أو الخريطة المدمجة) ليفتح مباشرة.",
                "استفد من زر الخريطة المصغرة العائمة في الشريط العلوي لمتابعة الطريق دون مغادرة الشاشة الرئيسية."
            ),
            proTipAr = "تعمل نقاط التحذير الشخصية والتنبيه الصوتي بالكامل حتى لو انقطع الإنترنت في الطرق السريعة والبر.",
            icon = Icons.Rounded.Map
        ),
        InteractiveTourStep(
            id = "tour_media",
            destination = CockpitDestination.MEDIA,
            badgeAr = "تبويب القرآن",
            titleAr = "القرآن الكريم والإذاعات والصوتيات",
            summaryAr = "مكتبة إذاعات قرآن كريم وأذكار مدمجة مع مشغل صوتي واضح يناسب القيادة الليلية والنهارية.",
            bulletsAr = listOf(
                "تنقّل بسهولة بين الإذاعات المباشرة والتصنيفات القرآنية بضغطات كبيرة.",
                "يمكنك إضافة ملفاتك الصوتية المحلية وتشغيلها بالترتيب أو العشوائي.",
                "ينخفض الصوت تلقائياً وبهدوء لحظة تنبيه الطريق ثم يعود لمستواه دون أن ينقطع."
            ),
            proTipAr = "تحكم بالصوت والتشغيل بسهولة وأمان حتى أثناء التنقل بين تبويبات التطبيق الأخرى.",
            icon = Icons.Rounded.GraphicEq
        ),
        InteractiveTourStep(
            id = "tour_maintenance",
            destination = CockpitDestination.MAINTENANCE,
            badgeAr = "تبويب الصيانة",
            titleAr = "متابعة الصيانة الدورية بالكيلومترات",
            summaryAr = "لا تنسَ موعد تغيير الزيت أو الفلاتر أبداً؛ التطبيق يحسب المسافة المقطوعة تلقائياً وينبهك قبل الموعد.",
            bulletsAr = listOf(
                "أدخل قراءة عداد المسافات الحالي مرة واحدة ليبدأ التتبع الدقيق مع كل مشوار.",
                "اضغط «تمت الصيانة» لإعادة التصفير وحفظ سجل الصيانة بالتاريخ والكيلومتر.",
                "أضف تذكيرات مخصصة لأي قطعة (بطارية، كفرات، فحمات، بواجي) وحدد مسافتها."
            ),
            proTipAr = "تظهر تنبيهات الصيانة الحرجة تلقائياً وتُدمج مع تقرير المستشار الذكي لسيارتك.",
            icon = Icons.Rounded.Build
        ),
        InteractiveTourStep(
            id = "tour_vehicle",
            destination = CockpitDestination.VEHICLE,
            badgeAr = "تبويب السيارة",
            titleAr = "فحص السيارة المباشر وOBD2 والإطارات",
            summaryAr = "راقب صحة سيارتك الحقيقية: حرارة المحرك، حرارة القير، جهد البطارية، وضغط الإطارات الأربعة.",
            bulletsAr = listOf(
                "اربط قطعة OBD2 عبر البلوتوث أو الواي فاي لقراءة بيانات كمبيوتر السيارة لحظياً.",
                "يقرأ التطبيق رقم الشاصي (VIN) تلقائياً عند الاتصال بـ OBD2 لتخصيص نصائح المستشار الذكي.",
                "تصلك تنبيهات فورية عند ارتفاع الحرارة أو انخفاض ضغط أي إطار لحماية السيارة."
            ),
            proTipAr = "يمكنك ضبط حدود التنبيه للحرارة وضغط الإطارات من الإعدادات › التنبيهات والنظام.",
            icon = Icons.Rounded.DirectionsCar
        ),
        InteractiveTourStep(
            id = "tour_phone",
            destination = CockpitDestination.PHONE,
            badgeAr = "تبويب الاتصال",
            titleAr = "المكالمات السريعة وربط الهاتف",
            summaryAr = "اتصل بأرقامك المهمة بسرعة وأمان عبر لوحة أرقام كبيرة ومربوطة بتطبيق الهاتف أو البلوتوث.",
            bulletsAr = listOf(
                "لوحة اتصال واضحة بأزرار واسعة مناسبة للاستخدام على شاشة السيارة.",
                "يمكنك اختيار تطبيق الاتصال الافتراضي في الشاشة أو بدء محادثة واتساب مباشرة.",
                "يعرض حالة اتصال البلوتوث بشكل فوري للتأكد من جاهزية المكالمات."
            ),
            proTipAr = "أبقِ هاتفك متصلاً ببلوتوث الشاشة للاستفادة الفورية من الرد والمكالمات.",
            icon = Icons.Rounded.Call
        ),
        InteractiveTourStep(
            id = "tour_settings",
            destination = CockpitDestination.CUSTOMIZE,
            settingsMainTab = SettingsMainTab.VEHICLE_SMART,
            badgeAr = "تبويب الإعدادات",
            titleAr = "التخصيص الكامل، التحديثات، وزر الاستعلام (؟)",
            summaryAr = "تحكم بكل تفصيلة في الشكل والألوان والخطوط واللانشر والتحديثات المباشرة، وعد للشرح في أي وقت.",
            bulletsAr = listOf(
                "ابحث عن أي إعداد بكلمة واحدة في شريط البحث العلوي أو تنقل بين التبويبات السبعة.",
                "من «اللانشر والتحديثات» يمكنك تثبيت أحدث إصدار بضغطة زر وتعيين التطبيق كواجهة رئيسية.",
                "اضغط أيقونة الاستعلام (؟) أعلى الإعدادات في أي وقت لتفعيل «وضع الشرح الفوري» لكل تبويب أو إعادة هذه الجولة."
            ),
            proTipAr = "فعّل «وضع الاستعلام الفوري» لتظهر لك بطاقة شرح مبسّطة أعلى كل تبويب تدخل عليه تلقائياً!",
            icon = Icons.Rounded.Settings
        )
    )

    val quickGestureTips: List<QuickGestureTip> = listOf(
        QuickGestureTip(
            titleAr = "الضغط المطوّل على أدوات الرئيسية",
            descriptionAr = "حرّك أي أداة (العداد، السيارة، الطقس، الصلاة) واسحبها بحرية أو غيّر حجمها.",
            icon = Icons.Rounded.TouchApp
        ),
        QuickGestureTip(
            titleAr = "الضغط السريع على عداد السرعة",
            descriptionAr = "بدّل شكل العداد وتصميمه وحجمه فوراً دون الدخول للإعدادات.",
            icon = Icons.Rounded.Speed
        ),
        QuickGestureTip(
            titleAr = "زر المثلث التحذيري (بدون نت)",
            descriptionAr = "بضغطة واحدة تحفظ موقع مطب أو حفرة أو ساهر ويذكّرك به التطبيق في كل مشوار.",
            icon = Icons.Rounded.Warning
        ),
        QuickGestureTip(
            titleAr = "الضغط 5 ثوانٍ على شعار السيارة",
            descriptionAr = "افتح قائمة اختيار ماركة وموديل ولون سيارتك مباشرة من الشريط العلوي.",
            icon = Icons.Rounded.DirectionsCar
        )
    )

    fun helpForMainTab(destination: CockpitDestination): ContextualTabHelpInfo = when (destination) {
        CockpitDestination.COCKPIT -> ContextualTabHelpInfo(
            id = "help_cockpit",
            badgeAr = "شرح الرئيسية",
            titleAr = "الشاشة الرئيسية للقيادة",
            summaryAr = "تعرض سرعتك المباشرة، مجسم السيارة ثلاثي الأبعاد، الطقس، الصلاة، عداد الرحلة، وزر حفظ نقاط التحذير.",
            highlightsAr = listOf(
                "اضغط مطوّلاً على أي أداة لتحريكها وتغيير حجمها بحرية.",
                "اضغط على عداد السرعة لتغيير شكله، واضغط المثلث لحفظ مطب أو ساهر فوراً."
            ),
            proTipAr = "زر الخريطة المصغرة والترتيب موجودان دائماً في الشريط العلوي.",
            icon = Icons.Rounded.Home
        )

        CockpitDestination.APPS -> ContextualTabHelpInfo(
            id = "help_apps",
            badgeAr = "شرح التطبيقات",
            titleAr = "تطبيقات الشاشة والاختصارات",
            summaryAr = "افتح أي تطبيق مثبّت على شاشة السيارة بسرعة، أو استخدم البحث للوصول الفوري.",
            highlightsAr = listOf(
                "تظهر التطبيقات مرتبة وبأيقونات واضحة لسهولة اللمس.",
                "يمكنك تثبيت تطبيقاتك المفضلة داخل الشريط السفلي من إعدادات الترتيب."
            ),
            proTipAr = "لتحديث القائمة بعد تثبيت تطبيق جديد، اضغط زر التحديث أعلى الصفحة.",
            icon = Icons.Rounded.Apps
        )

        CockpitDestination.NAVIGATION -> ContextualTabHelpInfo(
            id = "help_navigation",
            badgeAr = "شرح الخرائط",
            titleAr = "الخريطة الحية والملاحة السريعة",
            summaryAr = "تتابع موقعك المباشر وتعرض كل نقاط التحذير الشخصية المحفوظة فوق الطريق، مع فتح سريع لتطبيق الملاحة.",
            highlightsAr = listOf(
                "اختر تطبيق الملاحة المفضل (خرائط جوجل، Waze، أو المدمجة).",
                "تظهر نقاطك المحفوظة (مطب / حفرة / ساهر / خطر) مباشرة على الخريطة."
            ),
            proTipAr = "يمكنك فتح الخريطة المصغرة العائمة فوق الرئيسية من الشريط العلوي.",
            icon = Icons.Rounded.Map
        )

        CockpitDestination.MEDIA -> ContextualTabHelpInfo(
            id = "help_media",
            badgeAr = "شرح القرآن والصوتيات",
            titleAr = "إذاعات القرآن والملفات الصوتية",
            summaryAr = "شغّل إذاعات القرآن الكريم والأذكار أو أضف ملفاتك الصوتية المحلية بتحكم مريح أثناء القيادة.",
            highlightsAr = listOf(
                "اختر التصنيف أو الإذاعة واضغط تشغيل؛ يستمر الصوت أثناء التنقل بين التبويبات.",
                "عند صدور تنبيه طريق ينخفض الصوت مؤقتاً ثم يعود تلقائياً بدون انقطاع."
            ),
            proTipAr = "استخدم زر إضافة صوتيات محلية لتشغيل مقاطعك المخزّنة على الجهاز.",
            icon = Icons.Rounded.GraphicEq
        )

        CockpitDestination.MAINTENANCE -> ContextualTabHelpInfo(
            id = "help_maintenance",
            badgeAr = "شرح الصيانة",
            titleAr = "جدول الصيانة بالكيلومترات",
            summaryAr = "يتابع زيت المحرك والقير والفلاتر تلقائياً حسب عداد سيارتك وينبهك قبل انتهاء المسافة.",
            highlightsAr = listOf(
                "حدّث قراءة العداد الحالي ثم اضغط «تمت الصيانة» بعد كل خدمة لحفظها في السجل.",
                "أضف تذكيرات مخصصة للبطارية أو الكفرات أو الفحمات بالمسافة التي تناسبك."
            ),
            proTipAr = "كلما كانت قراءة العداد دقيقة، أصبحت تنبيهات الصيانة والمستشار الذكي أدق.",
            icon = Icons.Rounded.Build
        )

        CockpitDestination.VEHICLE -> ContextualTabHelpInfo(
            id = "help_vehicle",
            badgeAr = "شرح السيارة",
            titleAr = "بيانات السيارة المباشرة وOBD2",
            summaryAr = "راقب حرارة المحرك والقير والبطارية وضغط الإطارات الأربعة عبر قطعة الفحص OBD2.",
            highlightsAr = listOf(
                "اضغط «ربط OBD2» لاختيار قطعتك (بلوتوث أو واي فاي) وتفعيل الاتصال التلقائي.",
                "تصلك تنبيهات فورية عند ارتفاع الحرارة أو انخفاض ضغط أي إطار."
            ),
            proTipAr = "يمكنك اختبار شاشة تنبيه الإطارات والتبديل بين PSI وBAR من الإعدادات.",
            icon = Icons.Rounded.DirectionsCar
        )

        CockpitDestination.PHONE -> ContextualTabHelpInfo(
            id = "help_phone",
            badgeAr = "شرح الاتصال",
            titleAr = "الاتصال السريع والبلوتوث",
            summaryAr = "أجرِ مكالماتك بسرعة عبر أزرار كبيرة واضحة أو انتقل مباشرة لتطبيق الاتصال الافتراضي في الشاشة.",
            highlightsAr = listOf(
                "تأكد من اتصال جوالك ببلوتوث الشاشة ليظهر مؤشر الاتصال باللون الأخضر.",
                "يمكنك تحديد تطبيق الهاتف المفضل لديك لفتحه بضغطة واحدة."
            ),
            proTipAr = "اللوحة مصممة بأزرار عريضة لتقليل أخطاء اللمس داخل السيارة.",
            icon = Icons.Rounded.Call
        )

        CockpitDestination.CUSTOMIZE -> helpForSettingsTab(SettingsMainTab.VEHICLE_SMART)
    }

    fun helpForSettingsTab(tab: SettingsMainTab): ContextualTabHelpInfo = when (tab) {
        SettingsMainTab.VEHICLE_SMART -> ContextualTabHelpInfo(
            id = "help_settings_vehicle_smart",
            badgeAr = "شرح الإعدادات • السيارة والذكي",
            titleAr = "هوية السيارة والمستشار الذكي (VIN)",
            summaryAr = "عدّل اسم وماركة وموديل سيارتك، وأدخل رقم الشاصي ليقدّم لك المستشار الذكي جدول صيانة ومواصفات دقيقة.",
            highlightsAr = listOf(
                "من «هوية السيارة» اختر الماركة والموديل واللون واسم السيارة الظاهر في الشاشة.",
                "من «المستشار والشاصي» أدخل رقم الشاصي أو اقرأه عبر OBD2 للحصول على تقرير شامل."
            ),
            proTipAr = "اضغط على أيقونة (؟) أعلى الإعدادات لإيقاف الشرح أو إعادة الجولة التفاعلية الكاملة.",
            icon = Icons.Rounded.DirectionsCar
        )

        SettingsMainTab.LAUNCHER_UPDATES -> ContextualTabHelpInfo(
            id = "help_settings_launcher_updates",
            badgeAr = "شرح الإعدادات • اللانشر والتحديثات",
            titleAr = "تعيين اللانشر والتحديث المباشر",
            summaryAr = "عيّن التطبيق كواجهة رئيسية دائمة لشاشة السيارة، وتحقق من أحدث التحديثات وثبّتها بضغطة زر.",
            highlightsAr = listOf(
                "عند توفر إصدار جديد يظهر مؤشر أخضر ويمكنك تحميله وتثبيته مباشرة من هنا.",
                "تفعيل خيار اللانشر يجعل التطبيق يفتح تلقائياً عند تشغيل السيارة."
            ),
            proTipAr = "يتم فحص التحديثات تلقائياً فور فتح هذا التبويب.",
            icon = Icons.Rounded.SystemUpdate
        )

        SettingsMainTab.THEMES_WALLPAPERS -> ContextualTabHelpInfo(
            id = "help_settings_themes",
            badgeAr = "شرح الإعدادات • الثيمات والخلفيات",
            titleAr = "الثيمات الجاهزة والخلفيات الفاخرة",
            summaryAr = "غيّر مظهر الشاشة بالكامل بضغطة واحدة عبر ثيمات جاهزة أو اختر خلفية مدن وصحارى ليلية ونهارية.",
            highlightsAr = listOf(
                "الثيم الجاهز يضبط الخلفية واللون والخط والشكل بتناسق فوري.",
                "يمكنك التحكم بشفافية الصناديق لإبراز الخلفية أو زيادة وضوح النص."
            ),
            proTipAr = "جرّب الخلفيات الداكنة للقيادة الليلية لراحة أكبر للعين.",
            icon = Icons.Rounded.AutoAwesome
        )

        SettingsMainTab.COLORS_TYPOGRAPHY -> ContextualTabHelpInfo(
            id = "help_settings_colors",
            badgeAr = "شرح الإعدادات • الألوان والخطوط",
            titleAr = "ألوان الأيقونات والخط العربي وراحة العين",
            summaryAr = "خصّص لون التمييز وألوان الأشرطة ونوع وحجم الخط العربي ومستوى فلتر راحة العين.",
            highlightsAr = listOf(
                "اختر لوناً موحّداً لكل الواجهة أو لوّن الشريط العلوي والأوسط والسفلي بشكل مستقل.",
                "كبّر حجم الخط وفعّل الخط العريض لقراءة أسرع أثناء القيادة."
            ),
            proTipAr = "يمكنك استعادة الألوان الافتراضية للثيم في أي لحظة بضغطة واحدة.",
            icon = Icons.Rounded.Palette
        )

        SettingsMainTab.GAUGES_WEATHER -> ContextualTabHelpInfo(
            id = "help_settings_gauges",
            badgeAr = "شرح الإعدادات • العدادات والطقس",
            titleAr = "شكل عداد السرعة والرحلة والطقس",
            summaryAr = "اختر تصميم عداد السرعة ولون شريطه، واضبط عداد الرحلة ومؤثرات الطقس على الشاشة.",
            highlightsAr = listOf(
                "يدعم التطبيق عدة أشكال احترافية لعداد السرعة مع تحكم دقيق بالحجم.",
                "يمكنك اختيار مؤثرات طقس حية (مطر، غبار، صحو) أو إيقافها لمظهر هادئ."
            ),
            proTipAr = "تفعيل تتبع الرحلة في الخلفية يحافظ على حساب المسافة حتى لو فتحت خرائط جوجل.",
            icon = Icons.Rounded.Speed
        )

        SettingsMainTab.SCREEN_LAYOUT -> ContextualTabHelpInfo(
            id = "help_settings_layout",
            badgeAr = "شرح الإعدادات • الشاشة والترتيب",
            titleAr = "أبعاد الشاشة وترتيب التبويبات والأدوات",
            summaryAr = "اضبط مقياس الواجهة ليناسب شاشتك (7 إلى 15 بوصة) ورتّب أو أخفِ التبويبات وأدوات الرئيسية.",
            highlightsAr = listOf(
                "الوضع التلقائي يضبط الأبعاد ذكياً، ويمكنك التعديل اليدوي للهوامش وأمان الشريط الجانبي.",
                "رتّب أيقونات الشريط السفلي والعلوي أو فعّل وضع التعديل المباشر على الرئيسية."
            ),
            proTipAr = "استخدم زر «إعادة الترتيب الافتراضي» متى أردت الرجوع للشكل الأصلي.",
            icon = Icons.Rounded.DashboardCustomize
        )

        SettingsMainTab.ALERTS_SYSTEM -> ContextualTabHelpInfo(
            id = "help_settings_alerts",
            badgeAr = "شرح الإعدادات • التنبيهات والنظام",
            titleAr = "التنبيهات، نقاط التحذير، OBD2، والترخيص",
            summaryAr = "تحكم بتنبيهات السرعة والحرارة والإطارات، ونقاط التحذير الشخصية، وإعدادات OBD2، وحساب الترخيص.",
            highlightsAr = listOf(
                "فعّل نقاط التحذير الشخصية والتعويض الذكي وتصدير/استيراد حزم النقاط من هنا.",
                "اضبط حدود تنبيه السرعة وحرارة المحرك والقير وضغط الإطارات حسب سيارتك."
            ),
            proTipAr = "يمكنك إدارة حساب Google والترخيص السحابي بسهولة من قسم الحماية أسفل هذا التبويب.",
            icon = Icons.Rounded.NotificationsActive
        )
    }
}
