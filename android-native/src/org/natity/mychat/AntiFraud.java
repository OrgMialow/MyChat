package org.natity.mychat;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/** 完全本地的防诈骗规则引擎：不联网、不落盘、不记录输入内容。 */
class AntiFraud {
    static class Risk {
        int level;          // 0 未见风险，1 中风险，2 高风险
        String title;
        String reason;
        String advice;
        List<String> hits = new ArrayList<>();
    }

    private static final String[] HIGH = new String[]{
            "验证码", "屏幕共享", "安全账户", "保证金", "解冻费", "刷单", "返利",
            "中奖", "通缉令", "逮捕令", "资金核查", "注销校园贷", "征信修复",
            "冒充公检法", "急用钱", "先转", "转账到", "汇款到", "把钱转", "贷款验资"
    };
    private static final String[] MEDIUM = new String[]{
            "转账", "汇款", "打款", "借钱", "借款", "投资", "理财", "稳赚", "内幕",
            "USDT", "虚拟币", "充值", "二维码", "扫码", "下载链接", "安装包",
            "银行卡号", "身份证号", "密码", "换号了", "新号码", "这个号是我"
    };

    public static Risk check(String raw) {
        Risk r = new Risk();
        if (raw == null) raw = "";
        String text = raw.trim();
        if (text.isEmpty()) { r.level = 0; r.title = "未检测"; r.advice = ""; return r; }
        String lower = text.toLowerCase();
        LinkedHashSet<String> set = new LinkedHashSet<>();
        int score = 0;
        for (String w : HIGH) {
            if (text.contains(w)) { set.add(w); score += 3; }
        }
        for (String w : MEDIUM) {
            if (text.contains(w)) { set.add(w); score += 2; }
        }
        String[] links = new String[]{ "http://", "https://", "www.", ".apk", ".xyz", ".top" };
        for (String w : links) {
            if (lower.contains(w)) { set.add(w); score += 2; }
        }
        r.hits = new ArrayList<>(set);
        if (score >= 3) {
            r.level = 2;
            r.title = "高风险 · 疑似诈骗话术";
            r.reason = r.hits.isEmpty() ? "命中高风险特征" : "命中：" + join(r.hits);
            r.advice = "立即停止操作：不要转账、不要提供验证码或开启屏幕共享，不要点击链接或安装 APK。请通过原号码、视频或当面核实对方身份。";
        } else if (score >= 1) {
            r.level = 1;
            r.title = "中风险 · 请核实对方身份";
            r.reason = "命中：" + join(r.hits);
            r.advice = "涉及资金、验证码或陌生链接时先暂停操作；通过原号码或当面确认对方身份，切勿点击陌生链接或安装来源不明的应用。";
        } else {
            r.level = 0;
            r.title = "未发现明显风险";
            r.reason = "本地规则未命中诈骗特征";
            r.advice = "仍需保持警惕：不向陌生人转账、不提供验证码、不开启屏幕共享。";
        }
        return r;
    }

    public static String brief(Risk r) {
        if (r == null || r.level <= 0) return "";
        if (r.level >= 2) return "防诈骗提醒 · 疑似诈骗话术，请勿转账或提供验证码";
        return "防诈骗提醒 · 涉及资金/隐私，请先核实对方身份";
    }

    private static String join(List<String> list) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(" / ");
            sb.append(list.get(i));
        }
        return sb.toString();
    }
}
