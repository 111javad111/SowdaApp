package com.example.arioonefactor.utils.guide

import androidx.annotation.DrawableRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.arioonefactor.R

/**
 * ═══════════════════════════════════════════════════════════════
 *  منبع واحد محتوای راهنما
 *
 *  ⚠️ فلسفهٔ این فایل:
 *  همهٔ متن‌های آموزشی *فقط* اینجا نوشته می‌شوند.
 *  هم دیالوگ بار اول و هم صفحهٔ «راهنمای برنامه» از همین
 *  می‌خوانند. اگر دو جا بنویسی، شش ماه بعد یکی به‌روز
 *  می‌شود و آن یکی نه.
 * ═══════════════════════════════════════════════════════════════
 */

/** یک گام آموزشی — یک صفحه از دیالوگ */
data class GuideStep(
    val title: String,
    val body: String,
    /** تصویر آموزشی. اگر null باشد، آیکون بخش نشان داده می‌شود */
    @DrawableRes val image: Int? = null,
    /** نکتهٔ اختیاری — با پس‌زمینهٔ متفاوت نمایش داده می‌شود */
    val tip: String? = null
)

/** یک بخش از اپ — مجموعهٔ گام‌هایش */
data class GuideTopic(
    /** کلید یکتا — همین در DataStore ذخیره می‌شود */
    val key: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val steps: List<GuideStep>
)


/* ═══════════════════════════════════════════════════════════════
 *  محتوا
 *
 *  ⚠️ برای هر گام یک اسکرین‌شات در res/drawable بگذار و
 *     image = R.drawable.guide_xxx را پر کن.
 *     تا وقتی خالی است، آیکون بخش نمایش داده می‌شود و
 *     چیزی نمی‌شکند.
 * ═══════════════════════════════════════════════════════════════ */

object AppGuide {

    const val DASHBOARD = "guide_dashboard"
    const val INVOICE = "guide_invoice"
    const val CUSTOMERS = "guide_customers"
    const val PRODUCTS = "guide_products"
    const val LEDGER = "guide_ledger"
    const val RECEIPTS = "guide_receipts"
    const val PRINT = "guide_print"
    const val CHART = "guide_chart"
    const val SETTING = "guide_setting"

    val topics: List<GuideTopic> = listOf(
        GuideTopic(key = "shopping", title = "خرید کاری و یادآور", subtitle = "ثبت خرید، چک‌لیست و هشدار سیستم", icon = Icons.Default.Home,
            steps = listOf(
                GuideStep("ثبت خرید", "از خانه وارد خرید کاری شوید؛ عنوان، فروشنده و اقلام را با مقدار و قیمت وارد کنید. فقط مبلغ پرداختی به‌صورت هزینه در دفتر نقدی ثبت می‌شود و مانده مشتری و قیمت کاتالوگ تغییر نمی‌کنند."),
                GuideStep("رسید و اصلاح خرید", "تصویر رسید را پیوست کنید. نسخهٔ فشرده در بکاپ رمزدار می‌ماند. در سوابق، خرید را ویرایش یا حذف کنید؛ هزینهٔ مرتبط نیز هم‌زمان اصلاح یا حذف می‌شود. خریدهای قدیمی تا زمان ویرایش، ثبت نقدی جدیدی ایجاد نمی‌کنند."),
                GuideStep("هشدار هنگام بسته‌بودن برنامه", "در یادآور خرید، چک‌لیست و تاریخ و ساعت یا روزهای هفته را مشخص کنید. اجازهٔ اعلان و هشدار دقیق را فعال کنید. بستن عادی مانع هشدار نیست؛ توقف اجباری، خاموشی گوشی و محدودیت سازنده خارج از کنترل برنامه‌اند."),
                GuideStep("تکمیل سفارش", "از اعلان، لیست را باز کنید یا ۱۰ دقیقه تعویق دهید. تیک هر قلم ذخیره می‌شود؛ با ثبت خرید، نام، تعداد و واحد به فرم خرید منتقل می‌شوند. برای پایان تکرار، خرید انجام شد را بزنید.")
            )),


        GuideTopic(
            key = DASHBOARD,
            title = "صفحهٔ خانه",
            subtitle = "نمای کلی کسب‌وکار",
            icon = Icons.Default.Home,
            steps = listOf(
                GuideStep(
                    title = "خوش آمدید",
                    body = "اینجا نمای کلی فروش امروز و دسترسی سریع به همهٔ " +
                            "بخش‌های برنامه را می‌بینید.",
                    // image = R.drawable.guide_dash_1
                ),
                GuideStep(
                    title = "موجودی فاکتور",
                    body = "بالای صفحه تعداد فاکتورهای باقی‌مانده نمایش داده می‌شود. " +
                            "با زدن روی آن می‌توانید حساب خود را شارژ کنید.",
                    tip = "هر فاکتور جدید یک عدد از موجودی کم می‌کند."
                ),
                GuideStep(
                    title = "نوار پایین",
                    body = "با نوار پایین بین پنج بخش اصلی جابه‌جا شوید: " +
                            "محصولات، مشتریان، خانه، فاکتورها و تنظیمات.",
                    tip = "می‌توانید انگشتتان را روی صفحه بکشید تا سریع‌تر جابه‌جا شوید."
                )
            )
        ),

        GuideTopic(
            key = INVOICE,
            title = "صدور فاکتور",
            subtitle = "ثبت فروش جدید",
            icon = Icons.Default.Description,
            steps = listOf(
                GuideStep(
                    title = "انتخاب مشتری",
                    body = "اول مشتری را انتخاب کنید. اگر مشتری جدید است، " +
                            "با دکمهٔ افزودن همان‌جا ثبتش کنید."
                ),
                GuideStep(
                    title = "افزودن کالا",
                    body = "کالاها را از لیست انتخاب کنید و تعداد هر کدام را وارد کنید. " +
                            "قیمت به‌صورت خودکار از اطلاعات محصول خوانده می‌شود.",
                    tip = "قیمت را می‌توانید برای همین فاکتور دستی تغییر دهید."
                ),
                GuideStep(
                    title = "تخفیف و مالیات",
                    body = "در پایین فاکتور می‌توانید تخفیف، مالیات و اجرت اضافه کنید. " +
                            "مبلغ نهایی خودکار حساب می‌شود."
                ),
                GuideStep(
                    title = "پرداخت",
                    body = "مبلغ دریافتی را وارد کنید. اگر کمتر از مبلغ فاکتور باشد، " +
                            "باقی‌مانده به حساب بدهی مشتری اضافه می‌شود.",
                    tip = "برای فروش کاملاً نسیه، مبلغ پرداختی را صفر بگذارید."
                )
            )
        ),

        GuideTopic(
            key = CUSTOMERS,
            title = "مشتریان",
            subtitle = "مدیریت حساب مشتری‌ها",
            icon = Icons.Default.Groups,
            steps = listOf(
                GuideStep(
                    title = "لیست مشتریان",
                    body = "همهٔ مشتری‌ها با مانده حسابشان اینجا هستند. " +
                            "قرمز یعنی بدهکار، سبز یعنی بستانکار."
                ),
                GuideStep(
                    title = "بدهی اولیه",
                    body = "موقع ثبت مشتری جدید، اگر از قبل با شما حساب داشته، " +
                            "مبلغ را در «بدهی اولیه» وارد کنید.",
                    tip = "این عدد در گزارش معین به‌عنوان «مانده اولیه» دیده می‌شود."
                ),
                GuideStep(
                    title = "ثبت دریافت",
                    body = "در صفحهٔ هر مشتری می‌توانید پرداختی‌های او را ثبت کنید — " +
                            "نقدی، چک، کارت به کارت یا حواله."
                )
            )
        ),

        GuideTopic(
            key = PRODUCTS,
            title = "محصولات",
            subtitle = "انبار و قیمت‌گذاری",
            icon = Icons.Default.Inventory,
            steps = listOf(
                GuideStep(
                    title = "افزودن محصول",
                    body = "نام، قیمت خرید و قیمت فروش را وارد کنید. " +
                            "عکس اختیاری است ولی پیدا کردن را آسان‌تر می‌کند."
                ),
                GuideStep(
                    title = "قیمت خرید و فروش",
                    body = "قیمت خرید برای محاسبهٔ سود استفاده می‌شود و در فاکتور " +
                            "به مشتری نشان داده نمی‌شود.",
                    tip = "بدون قیمت خرید، نمودار سود خالی می‌ماند."
                )
            )
        ),

        GuideTopic(
            key = LEDGER,
            title = "گزارش معین",
            subtitle = "ریز گردش حساب مشتری",
            icon = Icons.Default.Payments,
            steps = listOf(
                GuideStep(
                    title = "بازهٔ گزارش",
                    body = "با چیپ‌های بالای صفحه بازه را انتخاب کنید، یا با زدن روی " +
                            "کارت‌های تاریخ، بازهٔ دلخواه بسازید.",
                    tip = "چیپ «همه» یعنی از تاریخ ثبت مشتری تا امروز."
                ),
                GuideStep(
                    title = "خواندن جدول",
                    body = "هر فاکتور یک ردیف بدهکار است و هر دریافت یک ردیف بستانکار. " +
                            "ستون مانده، جمع تجمعی حساب را نشان می‌دهد."
                ),
                GuideStep(
                    title = "چاپ و اشتراک",
                    body = "با دکمه‌های پایین می‌توانید گزارش را روی پرینتر حرارتی چاپ " +
                            "کنید یا به‌صورت تصویر برای مشتری بفرستید."
                )
            )
        ),

        GuideTopic(
            key = RECEIPTS,
            title = "فاکتورها",
            subtitle = "بایگانی فروش",
            icon = Icons.AutoMirrored.Filled.ReceiptLong,
            steps = listOf(
                GuideStep(
                    title = "جستجو",
                    body = "فاکتورها را با نام مشتری یا شمارهٔ فاکتور پیدا کنید."
                ),
                GuideStep(
                    title = "پیش‌نمایش",
                    body = "با زدن روی هر فاکتور، پیش‌نمایش کامل آن باز می‌شود." +
                            "و می‌توانید چاپ یا ارسالش کنید."
                )
            )
        ),

        GuideTopic(
            key = PRINT,
            title = "چاپ حرارتی",
            subtitle = "اتصال به پرینتر بلوتوثی",
            icon = Icons.Default.Print,
            steps = listOf(
                GuideStep(
                    title = "جفت کردن پرینتر",
                    body = "اول از تنظیمات بلوتوث گوشی، پرینتر را Pair کنید. " +
                            "سپس در برنامه مخصوص پرینتر آنرا انتخاب کنید." +
                            "بعد در برنامه دکمهٔ چاپ را بزنید.",
                ),
                GuideStep(
                    title = "عرض کاغذ",
                    body = "در تنظیمات، عرض کاغذ پرینتر خود را انتخاب کنید: " +
                            "۵۸ یا ۸۰ میلی‌متر. اگر اشتباه باشد، چاپ بریده می‌شود."
                ),
                GuideStep(
                    title = "حین چاپ",
                    body = "روی دکمه درصد ارسال نمایش داده می‌شود. تا پایان کار " +
                            "گوشی را از پرینتر دور نکنید.",
                    tip = "فاکتور بلند چند ثانیه طول می‌کشد — این طبیعی است."
                )
            )
        ),

        GuideTopic(
            key = CHART,
            title = "آمار فروش",
            subtitle = "نمودارها و تحلیل",
            icon = Icons.Default.BarChart,
            steps = listOf(
                GuideStep(
                    title = "فروش و سود",
                    body = "نمودارها فروش و سود شما را روزانه، ماهانه و سالانه " +
                            "نشان می‌دهند.",
                    tip = "سود فقط وقتی درست است که قیمت خرید محصولات را وارد کرده باشید.\n" +
                    "با نگه داشتن دست روی نمودار اطلاعاتی از فروش اون روز نمایان میشه!",
                    image = R.drawable.chart_img_1
                ),
                GuideStep(
                    title = "فروش روز",
                    body = "این قسمت اقلام فروخته شده در روز را نشان میدهد و میزان فروش و سود را هم محاسبه میکند.",
                    tip = "اقلام فروخته شده روز های قبل را نمیتوان مشاهده کرد!",
                    image = R.drawable.chart_img_2
                )
            )
        ),

        GuideTopic(
            key = SETTING,
            title = "تنظیمات",
            subtitle = "اطلاعات فروشگاه و پشتیبان‌گیری",
            icon = Icons.Default.Settings,
            steps = listOf(
                GuideStep(
                    title = "اطلاعات فروشگاه",
                    body = "نام، شماره تماس، آدرس و شمارهٔ کارت شما در سربرگ " +
                            "همهٔ فاکتورها چاپ می‌شود.",
                    image = R.drawable.setting_img_1
                ),
                GuideStep(
                    title = "پرینتر",
                    body = "عرض کاغذ پرینتر خود را انتخاب کنید تا در هنگام چاپ مشکلی پیشنیاد.",
                    image = R.drawable.setting_img_3
                ),
                GuideStep(
                    title = "ظاهر برنامه",
                    body = "پوسته های آبی٬خاکستری یا دارک رو میتوانید انتخاب کنید.",
                    image = R.drawable.setting_img_2
                ),
                GuideStep(
                    title = "پشتیبان‌گیری",
                    body = "از اطلاعات خود نسخهٔ پشتیبان بگیرید و جایی امن نگه دارید.",
                    tip = "قبل از تعویض گوشی حتماً پشتیبان بگیرید.",
                    image = R.drawable.setting_img_4
                ),

            )
        )
    )

    /** یافتن یک بخش با کلیدش */
    fun topicOf(key: String): GuideTopic? = topics.firstOrNull { it.key == key }
}
