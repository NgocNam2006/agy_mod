package com.agy.ui;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;

/**
 * Beginner-friendly Onboarding Wizard, Live Setup Checklist,
 * 1-Tap Task Launcher ("Bạn muốn làm gì?"), and Plain-Language Glossary.
 */
public final class BeginnerGuideDialog {

    private BeginnerGuideDialog() {
    }

    public static void show(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;

        final File filesDir = activity.getFilesDir();
        final boolean hasGit = new File(filesDir, "usr/bin/git").exists();
        final boolean hasPython = new File(filesDir, "usr/bin/python").exists()
                || new File(filesDir, "usr/bin/python3").exists();
        final boolean hasNode = new File(filesDir, "usr/bin/node").exists();
        final int skillCount = countInstalledSkills(filesDir);
        final boolean hasShizukuBin = new File(filesDir, "usr/bin/rish").exists();

        final AgySheet sheet = AgySheet.create(
                activity,
                ModLang.t(activity, "Hướng dẫn nhanh cho Người mới", "Beginner Quick-Start Guide"),
                ModLang.t(activity, "4 bước thiết lập cơ bản & chọn việc bạn muốn làm ngay", "4-step setup checklist & 1-tap starter actions"));
        int d = sheet.dp(1);
        LinearLayout body = sheet.body();

        // Friendly welcome banner
        TextView intro = new TextView(activity);
        intro.setText(ModLang.t(activity,
                "Chào bạn mới! Bạn KHÔNG cần biết hết mọi công cụ ngay từ đầu.\nChỉ cần làm theo 4 bước ngắn bên dưới hoặc chọn thẳng việc bạn muốn làm:",
                "Welcome! You don't need to learn every tool at once.\nFollow the quick checklist below or pick what you want to build right now:"));
        intro.setTextColor(AgySheet.COLOR_TEXT);
        intro.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        intro.setLineSpacing(2 * d, 1.15f);
        intro.setPadding(12 * d, 10 * d, 12 * d, 10 * d);
        intro.setBackground(AgySheet.cardBg(activity, AgySheet.COLOR_CARD_ACTIVE, AgySheet.COLOR_ACCENT));
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ilp.bottomMargin = 10 * d;
        intro.setLayoutParams(ilp);
        body.addView(intro);

        // SECTION 1: What do you want to do right now?
        addSectionTitle(activity, body, d, ModLang.t(activity, "1. BẠN MUỐN LÀM GÌ NGAY BÂY GIỜ?", "1. WHAT DO YOU WANT TO DO NOW?"));

        addStepCard(activity, body, d, sheet, "🚀", "#8B5CF6",
                ModLang.t(activity, "Tạo dự án Web / App mới từ đầu", "Start a New Web / App Project"),
                ModLang.t(activity, "Tự tạo sẵn thư mục, file mẫu & câu lệnh đầu tiên cho AI (không cần gõ lệnh)", "Auto-create starter files + git init + first AI prompt"),
                ModLang.t(activity, "Tạo ngay", "Start"),
                new Runnable() { public void run() { VibeToolsDialog.showProjectScaffolder(activity); } });

        addStepCard(activity, body, d, sheet, "🖥", "#0EA5E9",
                ModLang.t(activity, "Xem thử trang Web AI vừa code", "Preview the Web App AI Built"),
                ModLang.t(activity, "Mở xem trước localhost ngay trong app — có lỗi JS bấm 1 cái gửi AI tự sửa", "Live localhost preview + 1-tap send JS errors to AI"),
                ModLang.t(activity, "Xem thử", "Preview"),
                new Runnable() { public void run() { WebPreviewDialog.show(activity); } });

        addStepCard(activity, body, d, sheet, "⏪", "#22C55E",
                ModLang.t(activity, "Lưu mốc an toàn / Quay lại khi AI sửa lỗi", "Save Checkpoint / Undo Bad AI Edits"),
                ModLang.t(activity, "Lưu lại phiên bản đang chạy tốt — nếu sửa hỏng chỉ cần bấm Rollback 1 chạm", "Save working state & 1-tap Rollback if anything breaks"),
                "Git",
                new Runnable() { public void run() { VibeToolsDialog.showGitCheckpoint(activity); } });

        // SECTION 2: 4-Step Live Setup Checklist
        addSectionTitle(activity, body, d, ModLang.t(activity, "2. CHECKLIST THIẾT LẬP 4 BƯỚC", "2. 4-STEP SETUP CHECKLIST"));

        String toolsStatus = (hasGit && (hasPython || hasNode))
                ? ModLang.t(activity, "Đã sẵn sàng", "Ready")
                : ModLang.t(activity, "Nên cài", "Install");
        addStepCard(activity, body, d, sheet, (hasGit && (hasPython || hasNode)) ? "✓" : "1", "#10B981",
                ModLang.t(activity, "Bước 1: Cài công cụ lập trình (Node / Python / Git)", "Step 1: Install Coding Tools (Node / Python / Git)"),
                ModLang.t(activity,
                        "Trạng thái: Git=" + (hasGit ? "OK" : "Chưa") + ", Python=" + (hasPython ? "OK" : "Chưa") + ", Node=" + (hasNode ? "OK" : "Chưa") + ". Chạm để cài 1 chạm.",
                        "Status: Git=" + (hasGit ? "OK" : "No") + ", Python=" + (hasPython ? "OK" : "No") + ", Node=" + (hasNode ? "OK" : "No") + ". Tap to install."),
                toolsStatus,
                new Runnable() { public void run() { PkgStoreDialog.show(activity); } });

        addStepCard(activity, body, d, sheet, skillCount > 0 ? "✓" : "2", "#0EA5E9",
                ModLang.t(activity, "Bước 2: Cài kỹ năng (Skill) cho AI thông minh hơn", "Step 2: Install AI Skills"),
                ModLang.t(activity,
                        "Hiện có " + skillCount + " skill. Cài thêm bộ kỹ năng Web/Python/Firebase/GitHub giúp AI code chuẩn hơn.",
                        skillCount + " skill(s) installed. Add Web/Python/Firebase/GitHub skills for smarter coding."),
                skillCount > 0 ? (skillCount + " OK") : ModLang.t(activity, "Cài ngay", "Add"),
                new Runnable() { public void run() { SkillManagerDialog.show(activity); } });

        addStepCard(activity, body, d, sheet, "3", "#EC4899",
                ModLang.t(activity, "Bước 3: Chọn kiểu giao diện dễ nhìn nhất", "Step 3: Pick Your Favorite Layout"),
                ModLang.t(activity, "Chọn sẵn gói giao diện Mobile Thoải mái, Cyber Glass hoặc đổi cỡ chữ & hình nền", "1-tap presets: Mobile Comfort, Cyber Glass, font size & wallpaper"),
                ModLang.t(activity, "Tùy chỉnh", "Style"),
                new Runnable() { public void run() { UiStudioDialog.show(activity); } });

        addStepCard(activity, body, d, sheet, "4", "#F59E0B",
                ModLang.t(activity, "Bước 4 (Tùy chọn): Kết nối Shizuku nếu cần quyền ADB", "Step 4 (Optional): Connect Shizuku for ADB"),
                ModLang.t(activity,
                        hasShizukuBin ? "Chỉ cần bật nếu bạn muốn cài APK tự động hoặc bắt lỗi Android Logcat." : "Cần Shizuku nếu muốn bắt Logcat hoặc chạy lệnh ADB.",
                        "Only needed if you want to install APKs or capture Android Logcat crashes."),
                "Shizuku",
                new Runnable() { public void run() { DeviceInfoDialog.showShizukuConnector(activity); } });

        // Footer buttons: Plain-language Glossary & Open Mod Tools
        sheet.addSecondaryButton(activity, ModLang.t(activity, "Giải thích thuật ngữ (?)", "Glossary (?)"), new Runnable() {
            @Override
            public void run() {
                showGlossary(activity);
            }
        });
        sheet.addPrimaryButton(activity, ModLang.t(activity, "Mở Bảng Công cụ", "Open Tools"), new Runnable() {
            @Override
            public void run() {
                ModToolsDialog.show(activity);
            }
        });
        sheet.show();
    }

    public static void showGlossary(final MainActivity activity) {
        if (activity == null || activity.isFinishing()) return;
        String text = ModLang.t(activity,
                "• Live Web Preview: Trình duyệt mini ngay trong app để xem trang web AI vừa code (cổng 3000, 5173...) và gửi thẳng lỗi JS cho AI sửa.\n\n"
                + "• Project Scaffolder: Tạo nhanh 1 dự án mới hoàn chỉnh (HTML, React, Express, FastAPI...) chỉ với 1 chạm, không cần gõ lệnh.\n\n"
                + "• Git Checkpoint & Rollback: Giống 'lưu game' cho code. Bấm lưu trước khi nhờ AI sửa lớn — nếu hỏng chỉ cần bấm Rollback để quay lại.\n\n"
                + "• .env & API Keys Vault: Két sắt lưu các mã khóa API (Gemini, OpenAI, Supabase...) để dán 1 chạm vào dự án mà không lộ lên GitHub.\n\n"
                + "• Quick Skills: Bộ hướng dẫn chuyên môn giúp AI viết code chuẩn hơn theo từng ngôn ngữ (Web, Python, Firebase, GitHub...).\n\n"
                + "• Port Radar: Xem danh sách các web server đang chạy trên máy, lấy link Wi-Fi LAN mở xem trên máy tính hoặc tắt cổng bị treo.\n\n"
                + "• Prompt Snippets: Sổ tay lưu các câu lệnh bạn hay nhắn cho AI để bấm 1 cái là điền vào ô chat.\n\n"
                + "• Shizuku: Ứng dụng hỗ trợ cấp quyền ADB không cần root (chỉ cần nếu bạn muốn bắt lỗi Crash Android Logcat hoặc cài APK).\n\n"
                + "• Chế độ Cơ bản / Đầy đủ (Pro): Chế độ Cơ bản ẩn bớt công cụ chuyên sâu để giao diện gọn gàng. Bạn có thể chuyển sang Đầy đủ bất cứ lúc nào!",
                "• Live Web Preview: In-app mini browser to preview localhost web apps and send JS console errors straight to AI.\n\n"
                + "• Project Scaffolder: 1-tap starter project generator (HTML, React, Express, FastAPI) with git init.\n\n"
                + "• Git Checkpoint & Rollback: Like a save-point for your code — save before big AI edits, and 1-tap Rollback if anything breaks.\n\n"
                + "• .env & API Keys Vault: Private vault (chmod 600) to store API keys and inject them into any project's .env safely.\n\n"
                + "• Quick Skills: Curated instruction packs that teach the AI best practices for Web, Python, Firebase, GitHub, etc.\n\n"
                + "• Port Radar: Scans active localhost dev servers, copies your Wi-Fi LAN URL, or kills stuck ports.\n\n"
                + "• Prompt Snippets: Save your favorite prompts and insert them into chat in 1 tap.\n\n"
                + "• Simple vs Full (Pro) Mode: Simple mode hides advanced tools (MCP, SSH, Daemon, Logcat) so beginners stay focused. Switch anytime!");

        AgySheet.showMessage(activity,
                ModLang.t(activity, "Giải thích dễ hiểu các công cụ Mod", "Plain-Language Tool Glossary"),
                ModLang.t(activity, "Dành cho người mới bắt đầu", "For beginners"),
                text,
                ModLang.t(activity, "Quay lại Hướng dẫn", "Back to Guide"),
                new Runnable() {
                    @Override
                    public void run() {
                        show(activity);
                    }
                });
    }

    private static int countInstalledSkills(File filesDir) {
        int count = 0;
        File skillsDir = new File(filesDir, ".gemini/config/skills");
        File[] list = skillsDir.listFiles();
        if (list != null) {
            for (File f : list) {
                if (f.isDirectory() && new File(f, "SKILL.md").isFile()) count++;
            }
        }
        return count;
    }

    private static void addSectionTitle(MainActivity ctx, LinearLayout parent, int d, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(AgySheet.COLOR_ACCENT);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setPadding(4 * d, 8 * d, 4 * d, 5 * d);
        parent.addView(tv);
    }

    private static void addStepCard(MainActivity ctx, LinearLayout parent, int d, final AgySheet sheet,
                                    String badge, String colorHex, String title, String sub,
                                    String cta, final Runnable action) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(11 * d, 10 * d, 11 * d, 10 * d);
        card.setBackground(AgySheet.cardBg(ctx, AgySheet.COLOR_CARD, AgySheet.COLOR_BORDER));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.bottomMargin = 7 * d;
        card.setLayoutParams(clp);

        TextView icon = new TextView(ctx);
        icon.setText(badge);
        icon.setTextColor(Color.WHITE);
        icon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        icon.setTypeface(null, Typeface.BOLD);
        icon.setGravity(Gravity.CENTER);
        GradientDrawable ibg = new GradientDrawable();
        ibg.setColor(Color.parseColor(colorHex));
        ibg.setCornerRadius(10 * d);
        icon.setBackground(ibg);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(32 * d, 32 * d);
        ilp.rightMargin = 10 * d;
        icon.setLayoutParams(ilp);
        card.addView(icon);

        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView tTv = new TextView(ctx);
        tTv.setText(title);
        tTv.setTextColor(AgySheet.COLOR_TEXT);
        tTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tTv.setTypeface(null, Typeface.BOLD);
        col.addView(tTv);

        TextView sTv = new TextView(ctx);
        sTv.setText(sub);
        sTv.setTextColor(AgySheet.COLOR_MUTED);
        sTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        sTv.setPadding(0, 2 * d, 0, 0);
        col.addView(sTv);
        card.addView(col);

        TextView pill = new TextView(ctx);
        pill.setText(cta);
        pill.setTextColor(Color.parseColor("#E2E8F0"));
        pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        pill.setTypeface(null, Typeface.BOLD);
        pill.setPadding(8 * d, 4 * d, 8 * d, 4 * d);
        pill.setBackground(AgySheet.cardBg(ctx, AgySheet.COLOR_SURFACE, AgySheet.COLOR_BORDER));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        plp.leftMargin = 8 * d;
        pill.setLayoutParams(plp);
        card.addView(pill);

        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sheet.dismiss();
                if (action != null) action.run();
            }
        });
        parent.addView(card);
    }
}
