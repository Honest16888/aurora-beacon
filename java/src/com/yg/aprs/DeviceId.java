package com.yg.aprs;

import android.content.Context;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;

/**
 * 官方设备库 aprsorg/aprs-deviceid（CC BY-SA 2.0，署名见 NOTICE）。
 *
 * 数据：assets/deviceid/tocalls.txt，每行 `TOCALL \t 厂商 \t 型号 \t 类别`，
 * 由 tocalls.yaml 用 make_deviceid.py 生成（480 条、14 个官方类别）。
 * 按报文目的呼号（TOCALL）识别 厂商/型号/设备类别 —— 与 APRSLocus 同源。
 */
public final class DeviceId {

    private static volatile Map<String, String[]> table;
    private static volatile String[] wildcards;   // 含 '?' 的模式（如 AP4R??）

    private DeviceId() {
    }

    public static synchronized void load(Context ctx) {
        if (table != null || ctx == null) {
            return;
        }
        Map<String, String[]> m = new HashMap<String, String[]>(600);
        java.util.ArrayList<String> wc = new java.util.ArrayList<String>();
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(
                    ctx.getAssets().open("deviceid/tocalls.txt"), "UTF-8"));
            try {
                String line;
                while ((line = r.readLine()) != null) {
                    if (line.length() == 0) {
                        continue;
                    }
                    String[] p = line.split("\t", -1);
                    if (p.length < 1 || p[0].length() == 0) {
                        continue;
                    }
                    String vendor = p.length > 1 ? p[1] : "";
                    String model = p.length > 2 ? p[2] : "";
                    String cls = p.length > 3 ? p[3] : "";
                    m.put(p[0], new String[]{vendor, model, cls});
                    if (p[0].indexOf('?') >= 0) {
                        wc.add(p[0]);
                    }
                }
            } finally {
                r.close();
            }
        } catch (Throwable t) {
            NetLog.note("deviceid load failed: " + t);
        }
        table = m;
        wildcards = wc.toArray(new String[0]);
    }

    /**
     * 查 TOCALL → [厂商, 型号, 类别]；查不到返回 null。
     * 先精确，再按 '?' 通配（如 AP4R??）。
     */
    public static String[] lookup(String tocall) {
        Map<String, String[]> m = table;
        if (m == null || tocall == null || tocall.length() == 0) {
            return null;
        }
        String[] hit = m.get(tocall);
        if (hit != null) {
            return hit;
        }
        String[] wcs = wildcards;
        if (wcs != null) {
            for (int i = 0; i < wcs.length; i++) {
                if (match(wcs[i], tocall)) {
                    return m.get(wcs[i]);
                }
            }
        }
        return null;
    }

    private static boolean match(String pattern, String value) {
        if (pattern.length() != value.length()) {
            return false;
        }
        for (int i = 0; i < pattern.length(); i++) {
            char c = pattern.charAt(i);
            if (c != '?' && c != value.charAt(i)) {
                return false;
            }
        }
        return true;
    }

    /** 官方类别 → 中文（aprs-deviceid classes 段的 shown 的中译）。 */
    public static String classZh(String cls) {
        if (cls == null || cls.length() == 0) {
            return "";
        }
        if ("wx".equals(cls)) return "气象站";
        if ("tracker".equals(cls)) return "追踪器";
        if ("gadget".equals(cls)) return "小装置";
        if ("rig".equals(cls)) return "车台";
        if ("ht".equals(cls)) return "手台";
        if ("app".equals(cls)) return "手机应用";
        if ("software".equals(cls)) return "桌面软件";
        if ("daemon".equals(cls)) return "后台服务";
        if ("service".equals(cls)) return "网络服务";
        if ("network".equals(cls)) return "网络硬件";
        if ("digi".equals(cls)) return "中继台";
        if ("igate".equals(cls)) return "iGate";
        if ("dstar".equals(cls)) return "D-Star 电台";
        if ("satellite".equals(cls)) return "卫星台站";
        return cls;
    }
}
