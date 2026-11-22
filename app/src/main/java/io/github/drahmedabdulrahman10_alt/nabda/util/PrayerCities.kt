package io.github.drahmedabdulrahman10_alt.nabda.util

data class PrayerCity(
    val nameAr: String,
    val lat: Double,
    val lon: Double
)

object PrayerCities {
    val all: List<PrayerCity> = listOf(
        PrayerCity("القاهرة", 30.0444, 31.2357),
        PrayerCity("الجيزة", 30.0131, 31.2089),
        PrayerCity("الإسكندرية", 31.2001, 29.9187),
        PrayerCity("المنصورة", 31.0409, 31.3785),
        PrayerCity("طنطا", 30.7865, 31.0004),
        PrayerCity("الزقازيق", 30.5877, 31.5020),
        PrayerCity("الإسماعيلية", 30.5965, 32.2715),
        PrayerCity("السويس", 29.9668, 32.5498),
        PrayerCity("بورسعيد", 31.2653, 32.3019),
        PrayerCity("أسيوط", 27.1809, 31.1837),
        PrayerCity("سوهاج", 26.5570, 31.6948),
        PrayerCity("المنيا", 28.0871, 30.7618),
        PrayerCity("الأقصر", 25.6872, 32.6396),
        PrayerCity("أسوان", 24.0889, 32.8998),
        PrayerCity("مكة المكرمة", 21.4225, 39.8262),
        PrayerCity("المدينة المنورة", 24.4672, 39.6112),
        PrayerCity("الرياض", 24.7136, 46.6753),
        PrayerCity("جدة", 21.4858, 39.1925),
        PrayerCity("دبي", 25.2048, 55.2708),
        PrayerCity("الكويت", 29.3759, 47.9774),
        PrayerCity("الدوحة", 25.2854, 51.5310),
        PrayerCity("عمّان", 31.9454, 35.9284)
    )
}
