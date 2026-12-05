package com.shiaprayer.app;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Approximate Ja'fari prayer-time calculation. Verify local offsets against the Sistani office timetable. */
public final class PrayerTimesCalculator {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("HH:mm");
    private PrayerTimesCalculator() {}

    public static Map<String,String> calculate(LocalDate date, double latitude, double longitude, double fajrAngle, double maghribAngle, double ishaAngle) {
        Map<String,String> out = new LinkedHashMap<>();
        double jd = date.toEpochDay() + 2440587.5;
        double t = (jd - 2451545.0) / 36525.0;
        double l0 = norm(280.46646 + t*(36000.76983 + t*0.0003032));
        double m = 357.52911 + t*(35999.05029 - 0.0001537*t);
        double e = 0.016708634 - t*(0.000042037 + 0.0000001267*t);
        double c = Math.sin(rad(m))*(1.914602 - t*(0.004817+0.000014*t))
                + Math.sin(rad(2*m))*(0.019993-0.000101*t)+Math.sin(rad(3*m))*0.000289;
        double omega = 125.04 - 1934.136*t;
        double lambda = l0+c-0.00569-0.00478*Math.sin(rad(omega));
        double epsilon0 = 23+(26+((21.448-t*(46.815+t*(0.00059-t*0.001813)))/60.0))/60.0;
        double epsilon = epsilon0+0.00256*Math.cos(rad(omega));
        double decl = Math.toDegrees(Math.asin(Math.sin(rad(epsilon))*Math.sin(rad(lambda))));
        double y = Math.tan(rad(epsilon)/2); y*=y;
        double eq = 4*Math.toDegrees(y*Math.sin(2*rad(l0))-2*e*Math.sin(rad(m))
                +4*e*y*Math.sin(rad(m))*Math.cos(2*rad(l0))-0.5*y*y*Math.sin(4*rad(l0))
                -1.25*e*e*Math.sin(2*rad(m)));
        ZoneId zone = ZoneId.systemDefault();
        int offsetMinutes = date.atTime(12,0).atZone(zone).getOffset().getTotalSeconds()/60;
        double noon = 720 - 4*longitude - eq + offsetMinutes;
        double sunriseHour = hourAngle(latitude, decl, -0.833);
        double fajrHour = hourAngle(latitude, decl, -fajrAngle);
        double maghribHour = hourAngle(latitude, decl, -maghribAngle);
        double ishaHour = hourAngle(latitude, decl, -ishaAngle);
        double asrAltitude = Math.toDegrees(Math.atan(1.0/(1.0+Math.tan(Math.abs(rad(latitude-decl))))));
        double asrHour = hourAngle(latitude, decl, asrAltitude);
        out.put("fajr", fmt(date, zone, noon-fajrHour*4));
        out.put("sunrise", fmt(date, zone, noon-sunriseHour*4));
        out.put("dhuhr", fmt(date, zone, noon+2));
        out.put("asr", fmt(date, zone, noon+asrHour*4));
        out.put("maghrib", fmt(date, zone, noon+maghribHour*4));
        out.put("isha", fmt(date, zone, noon+ishaHour*4));
        return out;
    }
    /** Apply user-entered minute corrections to calculated times; this does not make the calculation an official timetable. */
    public static Map<String,String> applyOffsets(Map<String,String> times, android.content.SharedPreferences prefs) {
        Map<String,String> adjusted=new LinkedHashMap<>(times);
        String[] keys={"fajr","sunrise","dhuhr","asr","maghrib","isha"};
        for(String key:keys) {
            String value=adjusted.get(key);
            if(value==null || value.isEmpty()) continue;
            int offset=prefs.getInt("offset_"+key,0);
            try {
                java.time.LocalTime time=java.time.LocalTime.parse(value,FMT).plusMinutes(offset);
                adjusted.put(key,time.format(FMT));
            } catch(Exception ignored) {}
        }
        return adjusted;
    }

    private static double hourAngle(double lat, double decl, double altitude) {
        double v=(Math.sin(rad(altitude))-Math.sin(rad(lat))*Math.sin(rad(decl)))/(Math.cos(rad(lat))*Math.cos(rad(decl)));
        return Math.toDegrees(Math.acos(Math.max(-1,Math.min(1,v))));
    }
    private static String fmt(LocalDate d, ZoneId z, double minutes) {
        long m=Math.round(minutes); return LocalDateTime.of(d,LocalTime.MIDNIGHT).plusMinutes(m).atZone(z).format(FMT);
    }
    private static double rad(double x){return Math.toRadians(x);}
    private static double norm(double x){return ((x%360)+360)%360;}
}
