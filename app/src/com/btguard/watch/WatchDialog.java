package com.btguard.watch;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.TextView;

/** Full-screen black dialog that follows the watch's circular safe area. */
final class WatchDialog {
    private WatchDialog() {
    }

    static Dialog show(
            Activity activity,
            int titleRes,
            int messageRes,
            int positiveRes,
            final Runnable onPositive,
            int negativeRes) {
        final Dialog dialog = new Dialog(activity, R.style.WatchDialogTheme);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_watch);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(false);

        TextView title = (TextView) dialog.findViewById(R.id.dialog_title);
        TextView message = (TextView) dialog.findViewById(R.id.dialog_message);
        TextView positive = (TextView) dialog.findViewById(R.id.dialog_positive);
        TextView negative = (TextView) dialog.findViewById(R.id.dialog_negative);

        title.setText(titleRes);
        message.setText(messageRes);
        positive.setText(positiveRes);
        positive.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
                if (onPositive != null) {
                    onPositive.run();
                }
            }
        });

        if (negativeRes != 0) {
            negative.setText(negativeRes);
            negative.setVisibility(View.VISIBLE);
            negative.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialog.dismiss();
                }
            });
        } else {
            negative.setVisibility(View.GONE);
        }

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.BLACK));
            window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            Ui.prepareWindow(window);
        }

        dialog.show();
        Spring.enter(dialog.findViewById(R.id.dialog_title).getRootView());

        if (window != null) {
            window.setLayout(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT);
        }
        return dialog;
    }
}
