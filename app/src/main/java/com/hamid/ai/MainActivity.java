package com.hamid.ai;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    LinearLayout messages;
    EditText input;
    ScrollView scroll;
    ExecutorService executor = Executors.newSingleThreadExecutor();
    JSONArray history = new JSONArray();

    public void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(16,16,16,12);
        root.setBackgroundColor(Color.rgb(245,248,250));

        TextView title = new TextView(this);
        title.setText("HAMID AI");
        title.setTextSize(25);
        title.setTextColor(Color.rgb(20,90,65));
        title.setGravity(Gravity.CENTER);
        title.setPadding(8,12,8,16);
        root.addView(title);

        scroll = new ScrollView(this);
        messages = new LinearLayout(this);
        messages.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(messages);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        input = new EditText(this);
        input.setSingleLine(true);
        input.setHint("এখানে লিখুন...");
        bottom.addView(input,new LinearLayout.LayoutParams(0,-2,1));

        Button send = new Button(this);
        send.setText("পাঠান");
        bottom.addView(send);
        root.addView(bottom);
        setContentView(root);

        addMessage("HAMID AI", "আসসালামু আলাইকুম! Termux-এর AI Server চালু করে আমাকে প্রশ্ন করুন।");
        send.setOnClickListener(v -> sendMessage());
    }

    void addMessage(String who, String msg) {
        TextView t = new TextView(this);
        t.setText(who + ":\n" + msg);
        t.setTextSize(16);
        t.setTextColor(Color.BLACK);
        t.setPadding(14,12,14,12);
        t.setBackgroundColor(Color.WHITE);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2);
        p.setMargins(0,5,0,5);
        messages.addView(t,p);
        scroll.post(() -> scroll.fullScroll(ScrollView.FOCUS_DOWN));
    }

    String quickReply(String question) {
        String q = question.trim().toLowerCase();

        if (q.contains("সালাম") || q.contains("আসসালামু"))
            return "ওয়ালাইকুম আসসালাম! আপনাকে কীভাবে সাহায্য করতে পারি?";
        if (q.equals("hi") || q.equals("hello") || q.contains("হ্যালো"))
            return "হ্যালো! আমি HAMID AI। কী জানতে চান?";
        if (q.contains("কেমন আছ"))
            return "আমি ভালো আছি! আপনার কাজে সাহায্য করতে প্রস্তুত।";
        if (q.contains("ধন্যবাদ") || q.contains("thank"))
            return "আপনাকে স্বাগতম! আরও কিছু জানতে চাইলে বলুন।";
        if (q.contains("তুমি কে") || q.contains("তোমার নাম"))
            return "আমি HAMID AI। বাংলা ও ইংরেজিতে আপনাকে সাহায্য করার জন্য তৈরি।";
        if (q.contains("সাহায্য") || q.equals("help"))
            return "আমি সাধারণ প্রশ্ন, হিসাব ও তথ্য দিয়ে সাহায্য করতে পারি। কঠিন প্রশ্নের জন্য Local AI ব্যবহার করি।";
        if (q.contains("বিদায়") || q.equals("bye"))
            return "আবার কথা হবে। ভালো থাকবেন!";
        return null;
    }

    void sendMessage() {
        String question = input.getText().toString().trim();
        if(question.isEmpty()) return;
        input.setText("");
        addMessage("আপনি",question);
        String instant = quickReply(question);
        if (instant != null) {
            addMessage("HAMID AI",instant);
            return;
        }
        try {
            JSONObject user = new JSONObject();
            user.put("role","user");
            user.put("content",question);
            history.put(user);
        } catch(Exception e) {}
        executor.execute(() -> {
            String answer;
            try {
                URL url = new URL("http://127.0.0.1:8080/v1/chat/completions");
                HttpURLConnection c = (HttpURLConnection)url.openConnection();
                c.setRequestMethod("POST");
                c.setConnectTimeout(15000);
                c.setReadTimeout(120000);
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type","application/json");
                JSONObject body = new JSONObject();
                body.put("messages",history);
                body.put("temperature",0.7);
                body.put("max_tokens",512);
                try(OutputStream os=c.getOutputStream()) {
                    os.write(body.toString().getBytes("UTF-8"));
                }
                BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream()));
                StringBuilder s = new StringBuilder();
                String line;
                while((line=r.readLine())!=null) s.append(line);
                JSONObject result = new JSONObject(s.toString());
                answer = result.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content");
                JSONObject assistant = new JSONObject();
                assistant.put("role","assistant");
                assistant.put("content",answer);
                history.put(assistant);
                c.disconnect();
            } catch(Exception e) {
                answer = "ERROR: " + e.toString();
            }
            final String reply = answer;
            runOnUiThread(() -> addMessage("HAMID AI",reply));
        });
    }
}
