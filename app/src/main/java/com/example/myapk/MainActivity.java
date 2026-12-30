package com.example.myapk;
import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
public class MainActivity extends Activity {
 @Override public void onCreate(Bundle savedInstanceState) { super.onCreate(savedInstanceState);
 LinearLayout layout = new LinearLayout(this); layout.setOrientation(LinearLayout.VERTICAL); layout.setPadding(40,80,40,40);
 TextView title = new TextView(this); title.setText("My-apk"); title.setTextSize(28); layout.addView(title);
 TextView note = new TextView(this); note.setText("Первый Android-прототип. Авторизация Instagram пока не подключена."); layout.addView(note);
 Button open = new Button(this); open.setText("Открыть Instagram"); open.setOnClickListener(v -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.instagram.com/")))); layout.addView(open); setContentView(layout);
 }
}
