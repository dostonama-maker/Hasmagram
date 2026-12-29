package org.telegram.ui;

import android.content.Context;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.hasma.SupabaseClient;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;

public class HasmaLoginActivity extends BaseFragment {
    private EditText email;
    private EditText password;
    private TextView status;
    private Button signIn;
    private Button signUp;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle("HasmaGram");
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) finishFragment();
            }
        });

        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = AndroidUtilities.dp(24);
        box.setPadding(p, p, p, p);
        box.setBackgroundColor(0xFF080808);

        email = field(context, "Email или номер +999…", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        password = field(context, "Пароль или код из бота", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        signIn = button(context, "Войти", false);
        signUp = button(context, "Зарегистрироваться", true);
        status = new TextView(context);
        status.setTextColor(0xFFFFFFFF);
        status.setTextSize(15);

        box.addView(email);
        box.addView(password);
        Button getCode = button(context, "Получить код в боте", true);
        getCode.setOnClickListener(v -> askCode());
        box.addView(getCode);
        box.addView(signIn);
        box.addView(signUp);
        box.addView(status);
        fragmentView = box;
        return fragmentView;
    }

    private EditText field(Context context, String hint, int type) {
        EditText e = new EditText(context);
        e.setHint(hint);
        e.setInputType(type);
        e.setTextColor(0xFFFFFFFF);
        e.setHintTextColor(0x80FFFFFF);
        return e;
    }

    private Button button(Context context, String text, boolean register) {
        Button b = new Button(context);
        b.setText(text);
        b.setTextColor(0xFFFFFFFF);
        b.setBackgroundColor(register ? 0xFF160B25 : 0xFFA020F0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = AndroidUtilities.dp(12);
        b.setLayoutParams(lp);
        b.setOnClickListener(v -> submit(register));
        return b;
    }

    private void askCode() {
        String digits = email.getText().toString().replaceAll("[^0-9]", "");
        if (!digits.startsWith("999") || digits.length() != 11) {
            status.setText("Введите номер HasmaGram +999…");
            return;
        }
        status.setText("Отправляю запрос…");
        new Thread(() -> {
            String result;
            try {
                SupabaseClient.requestCode(digits);
                result = "Если номер зарегистрирован, код придёт в бот";
            } catch (Exception e) {
                result = "Ошибка: " + e.getMessage();
            }
            String message = result;
            AndroidUtilities.runOnUIThread(() -> status.setText(message));
        }).start();
    }

    private void submit(boolean register) {
        String mail = email.getText().toString().trim();
        String pass = password.getText().toString();
        if (mail.isEmpty() || pass.length() < 6) {
            status.setText("Введите email и пароль от 6 знаков");
            return;
        }
        signIn.setEnabled(false);
        signUp.setEnabled(false);
        status.setText("Подождите…");
        new Thread(() -> {
            String result;
            try {
                result = SupabaseClient.auth(register, mail, pass)
                        ? "Вход выполнен ✓" : "Проверьте почту и подтвердите email";
            } catch (Exception e) {
                result = "Ошибка: " + e.getMessage();
            }
            String message = result;
            AndroidUtilities.runOnUIThread(() -> {
                status.setText(message);
                signIn.setEnabled(true);
                signUp.setEnabled(true);
            });
        }).start();
    }
}
