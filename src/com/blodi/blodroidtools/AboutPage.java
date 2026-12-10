package com.blodi.blodroidtools;

import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** "About" tab: app name, version, what the app is, and creator. */
public class AboutPage {
    public static void build(MainActivity a, LinearLayout page) {
        Palette p = a.p;

        LinearLayout head = Ui.column(a);
        head.setGravity(Gravity.CENTER_HORIZONTAL);
        head.setPadding(0, a.dp(8), 0, a.dp(6));
        ImageView logo = new ImageView(a);
        logo.setImageResource(R.drawable.logo);
        logo.setContentDescription("App logo");
        head.addView(logo, Ui.lp(a.dp(96), a.dp(96)));
        TextView name = Ui.text(a, a.getString(R.string.app_name), 24, p.label, 700);
        name.setPadding(0, a.dp(12), 0, 0);
        head.addView(name);
        TextView ver = Ui.text(a, "Version " + a.versionName() + " (pre-release)", 15, p.secondary, 400);
        ver.setPadding(0, a.dp(4), 0, 0);
        head.addView(ver);
        page.addView(head, Ui.lp(-1, -2));

        page.addView(Ui.sectionHeader(a, p, "App info"));
        LinearLayout list = Ui.card(a, p);
        list.addView(Ui.listRow(a, p, "Name", a.getString(R.string.app_name), null, null));
        list.addView(Ui.separator(a, p, 18));
        list.addView(Ui.listRow(a, p, "Version", a.versionName() + " (" + a.versionCode() + ")", null, null));
        list.addView(Ui.separator(a, p, 18));
        list.addView(Ui.listRow(a, p, "Creator", "Blodi", null, null));
        list.addView(Ui.separator(a, p, 18));
        list.addView(Ui.listRow(a, p, "Published by", "Blodroid", null, null));
        page.addView(list, Ui.lp(-1, -2));

        page.addView(Ui.sectionHeader(a, p, "About this app"));
        LinearLayout about = Ui.card(a, p);
        TextView body = Ui.text(a,
                "Blodi Tools is a collection of handy phone tools, starting with a sensor tester and a "
                        + "temperature monitor. More tools will be added over time.\n\n"
                        + "Nothing leaves your phone. The step counter and heart rate sensors only work "
                        + "if you allow them.",
                16, p.label, 400);
        body.setLineSpacing(0, 1.2f);
        body.setPadding(a.dp(18), a.dp(14), a.dp(18), a.dp(16));
        about.addView(body);
        page.addView(about, Ui.lp(-1, -2));

        TextView foot = Ui.footer(a, p, "Made with ♥ by Blodi");
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, a.dp(22), 0, 0);
        page.addView(foot, Ui.lp(-1, -2));
    }
}
