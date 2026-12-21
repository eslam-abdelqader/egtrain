package eg.train;

/* loaded from: classes.dex */
final class Fmt {
    static final java.lang.String[] WEEK = {"الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"};
    static final java.lang.String[] DAY = {"الحد", "الاتنين", "الثلاث", "الأربع", "الخميس", "الجمعة", "السبت"};

    Fmt() {
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static java.lang.String ar(java.lang.String str) {
        java.lang.String str2;
        if (str == null || str.length() == 0) {
            return "";
        }
        java.lang.String[] split = str.split(":");
        int i2 = 0;
        try {
            i2 = java.lang.Integer.parseInt(split[0].trim());
        } catch (java.lang.Exception unused) {
        }
        if (split.length <= 1) {
            str2 = "00";
        } else if (split[1].length() == 1) {
            str2 = "0" + split[1];
        } else {
            str2 = split[1];
        }
        int i3 = i2 % 12;
        if (i3 == 0) {
            i3 = 12;
        }
        java.lang.StringBuilder sb = new java.lang.StringBuilder();
        sb.append(i3);
        sb.append(":");
        sb.append(str2);
        sb.append(" ");
        sb.append(i2 < 12 ? "ص" : "م");
        return sb.toString();
    }

    static java.lang.String dayLabel(java.util.Calendar calendar) {
        java.util.Calendar calendar2 = java.util.Calendar.getInstance();
        boolean equals = dmy(calendar).equals(dmy(calendar2));
        java.lang.String str = "";
        java.lang.String str2 = equals ? "النهاردة" : dmy(calendar).equals(dmy(new java.util.Date(calendar2.getTimeInMillis() + 86400000))) ? "بكرة" : "";
        java.lang.StringBuilder sb = new java.lang.StringBuilder();
        if (str2.length() > 0) {
            str = str2.concat(" · ");
        }
        sb.append(str);
        sb.append(WEEK[calendar.get(7) - 1]);
        sb.append(" ");
        sb.append(calendar.get(5));
        sb.append("/");
        sb.append(calendar.get(2) + 1);
        return sb.toString();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static java.lang.String dayName(int i2) {
        return (i2 < 0 || i2 >= 7) ? "" : DAY[i2];
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static java.lang.String daysNote(int[] iArr, boolean z2) {
        boolean z3;
        if (iArr == null) {
            if (z2) {
                return "مش شغال يوم الجمعة";
            }
            return null;
        }
        boolean[] zArr = new boolean[7];
        int length = iArr.length;
        int i2 = 0;
        int i3 = 0;
        while (true) {
            z3 = true;
            if (i2 >= length) {
                break;
            }
            int i4 = iArr[i2];
            if (i4 >= 0 && i4 < 7 && !zArr[i4]) {
                zArr[i4] = true;
                i3++;
            }
            i2++;
        }
        if (i3 == 7 || i3 == 0) {
            return null;
        }
        java.lang.StringBuilder sb = new java.lang.StringBuilder("شغال يوم ");
        for (int i5 = 0; i5 < 7; i5++) {
            if (zArr[i5]) {
                if (!z3) {
                    sb.append(" و");
                }
                sb.append(dayName(i5));
                z3 = false;
            }
        }
        sb.append(" بس");
        return sb.toString();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static java.lang.String disp(java.lang.String str) {
        return str == null ? "" : dtw(str).replace("المطريه دقهليه", "المطريه");
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static java.lang.String dist(double d2) {
        java.lang.StringBuilder sb;
        java.lang.String str;
        if (d2 >= 1000.0d) {
            sb = new java.lang.StringBuilder();
            sb.append(java.lang.Math.round(d2 / 100.0d) / 10.0d);
            str = " كم";
        } else {
            sb = new java.lang.StringBuilder();
            sb.append(java.lang.Math.round(d2 / 50.0d) * 50);
            str = " متر";
        }
        sb.append(str);
        return sb.toString();
    }

    static java.lang.String dmy(java.util.Calendar calendar) {
        return pad(calendar.get(5)) + "-" + pad(calendar.get(2) + 1) + "-" + calendar.get(1);
    }

    static java.lang.String dmy(java.util.Date date) {
        java.util.Calendar calendar = java.util.Calendar.getInstance();
        calendar.setTime(date);
        return dmy(calendar);
    }

    static java.lang.String dtw(java.lang.String str) {
        return str == null ? "" : str.replace("ـ", "");
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static java.lang.String dur(java.lang.String str, java.lang.String str2) {
        int mins = mins(str2) - mins(str);
        if (mins < 0) {
            mins += 1440;
        }
        return (mins / 60) + "س " + pad(mins % 60) + "د";
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static java.lang.String iso(java.lang.String str) {
        return (str == null || str.length() == 0) ? "" : "\u2068" + str + "\u2069";
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static int mins(java.lang.String str) {
        int i2;
        int i3 = 0;
        if (str == null) {
            return 0;
        }
        java.lang.String[] split = str.split(":");
        try {
            i2 = java.lang.Integer.parseInt(split[0].trim());
        } catch (java.lang.Exception unused) {
            i2 = 0;
        }
        if (split.length > 1) {
            try {
                i3 = java.lang.Integer.parseInt(split[1].trim());
            } catch (java.lang.Exception unused2) {
            }
        }
        return (i2 * 60) + i3;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static boolean nameHit(java.lang.String str, java.lang.String str2) {
        java.lang.String norm = norm(disp(str));
        if (norm.contains(str2)) {
            return true;
        }
        java.lang.String stripAl = stripAl(str2);
        return stripAl.length() > 0 && stripAl(norm).contains(stripAl);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static java.lang.String norm(java.lang.String str) {
        if (str == null) {
            return "";
        }
        java.lang.StringBuilder sb = new java.lang.StringBuilder(str.length());
        for (int i2 = 0; i2 < str.length(); i2++) {
            char charAt = str.charAt(i2);
            if ((charAt < 1611 || charAt > 1618) && charAt != 1600) {
                if (charAt == 1571 || charAt == 1573 || charAt == 1570 || charAt == 1649) {
                    charAt = 1575;
                }
                if (charAt == 1609) {
                    charAt = 1610;
                }
                if (charAt == 1577) {
                    charAt = 1607;
                }
                sb.append(charAt);
            }
        }
        return sb.toString().replaceAll("\\s+", " ").trim();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static java.lang.String pad(int i2) {
        java.lang.StringBuilder sb = i2 < 10 ? new java.lang.StringBuilder("0") : new java.lang.StringBuilder("");
        sb.append(i2);
        return sb.toString();
    }

    static java.lang.String stripAl(java.lang.String str) {
        return (str == null || str.length() <= 2 || !str.startsWith("ال")) ? str : str.substring(2);
    }
}
