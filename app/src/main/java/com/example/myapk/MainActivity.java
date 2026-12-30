package com.example.myapk;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.KeyguardManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int BG = 0xff171a1e, PANEL = 0xff272d34, GOLD = 0xffffce63, WHITE = 0xfff5f2ea, MUTED = 0xffb8c0c8;
    private static final int UNLOCK = 101, ENABLE_LOCK = 102, PICK_MEDIA = 103, EXPORT_MEDIA = 104;
    private static final String CUSTOM_TABS = "android.support.customtabs.action.CustomTabsService";
    private static final String EPHEMERAL = "androidx.browser.customtabs.category.EphemeralBrowsing";
    private LinearLayout page;
    private SharedPreferences prefs;
    private CollectionStore store;
    private boolean unlocked, authenticating, choosingFile, transferring;
    private Intent pendingShare;
    private Uri mediaSource;
    private String mediaMime;
    private int currentPage = 0;
    private String search = "";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("settings", MODE_PRIVATE);
        store = new CollectionStore(this);
        unlocked = !lockEnabled();
        if (lockEnabled()) getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        receive(getIntent());
        if (unlocked) showHome(); else showLocked();
    }
    @Override protected void onStart() {
        super.onStart();
        if (lockEnabled() && !unlocked) {
            showLocked();
            if (!authenticating) authenticate(false);
        } else {
            unlocked = true;
            processShare();
        }
    }
    @Override protected void onStop() {
        super.onStop();
        if (lockEnabled() && !authenticating && !choosingFile) {
            unlocked = false;
            pendingShare = null;
            showLocked();
        }
    }
    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        receive(intent);
        if (unlocked) processShare();
    }
    private void receive(Intent intent) {
        if (Intent.ACTION_SEND.equals(intent.getAction())) pendingShare = intent;
        setIntent(new Intent(this, MainActivity.class));
    }
    private boolean lockEnabled() { return prefs.getBoolean("lock", false); }
    private void authenticate(boolean enable) {
        if (authenticating) return;
        KeyguardManager kg = (KeyguardManager)getSystemService(KEYGUARD_SERVICE);
        if (kg == null || !kg.isDeviceSecure()) {
            message("Блокировка экрана", "Сначала установите PIN-код, пароль или графический ключ в настройках Android.");
            return;
        }
        Intent prompt = kg.createConfirmDeviceCredentialIntent("My-apk", "Подтвердите системную блокировку экрана");
        if (prompt == null) { message("Недоступно", "Android не предоставил системную форму подтверждения."); return; }
        authenticating = true;
        try { startActivityForResult(prompt, enable ? ENABLE_LOCK : UNLOCK); }
        catch (Exception e) { authenticating = false; message("Недоступно", "Не удалось открыть системную форму подтверждения."); }
    }
    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == UNLOCK || request == ENABLE_LOCK) {
            authenticating = false;
            if (result == RESULT_OK) {
                if (request == ENABLE_LOCK) {
                    prefs.edit().putBoolean("lock", true).apply();
                    getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
                }
                unlocked = true;
                if (request == ENABLE_LOCK) showSettings(); else showHome();
                processShare();
            } else if (request == UNLOCK) showLocked();
        } else if (request == PICK_MEDIA) {
            choosingFile = false;
            if (result == RESULT_OK && data != null && data.getData() != null) {
                Uri source = data.getData();
                try { prepareMedia(source, getContentResolver().getType(source)); }
                catch(Exception e) { message("Файл не принят", "Нет доступа к выбранному файлу."); }
            }
        } else if (request == EXPORT_MEDIA) {
            choosingFile = false;
            if (result == RESULT_OK && data != null && data.getData() != null && mediaSource != null) {
                copyMedia(mediaSource, data.getData());
            } else {
                mediaSource = null; mediaMime = null;
            }
        }
    }
    private int dp(float value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    private GradientDrawable rounded(int fill, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill); d.setCornerRadius(dp(14));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }
    private void base() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(22), dp(20), dp(22), dp(30));
        scroll.addView(page);
        setContentView(scroll);
    }
    private TextView line(LinearLayout parent, String content, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(content); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        t.setLineSpacing(dp(2), 1.05f);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2);
        p.setMargins(0,dp(4),0,dp(8)); parent.addView(t,p);
        return t;
    }
    private TextView line(String content, int size, int color, boolean bold) { return line(page,content,size,color,bold); }
    private void button(LinearLayout parent, String label, boolean primary, Runnable action) {
        Button b = new Button(this); b.setText(label); b.setAllCaps(false); b.setTextSize(16);
        b.setTextColor(primary ? BG : WHITE); b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setBackground(rounded(primary ? GOLD : PANEL, primary ? 0 : 0xff424a54));
        b.setPadding(dp(12),dp(11),dp(12),dp(11));
        b.setMinHeight(dp(50)); b.setMinimumHeight(dp(50));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2);
        p.setMargins(0,dp(5),0,dp(5)); parent.addView(b,p);
        b.setOnClickListener(v -> action.run());
    }
    private void button(String label, boolean primary, Runnable action) { button(page,label,primary,action); }
    private void brand() {
        ImageView image = new ImageView(this); image.setImageResource(R.drawable.apple);
        image.setContentDescription("Золотое яблоко");
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(76),dp(76)); p.gravity=Gravity.CENTER_HORIZONTAL;
        page.addView(image,p);
        TextView title = line("My-apk", 30, GOLD, true); title.setGravity(Gravity.CENTER);
    }
    private void showLocked() {
        base(); brand(); line("Приложение заблокировано", 21, WHITE, true);
        line("Для входа подтвердите системный PIN-код, пароль или графический ключ.",15,MUTED,false);
        button("Разблокировать",true,() -> authenticate(false));
    }
    private void showHome() {
        if (!unlocked) { showLocked(); return; }
        currentPage=0; base(); brand();
        line("Личное пространство для просмотра",16,MUTED,false);
        button("Лента", true, () -> openWeb(Links.HOME,false));
        button("Приватный сеанс", false, () -> openWeb(Links.HOME,true));
        button("Поиск и профили",false,() -> openWeb(Links.HOME+"explore/",false));
        button("Reels",false,() -> openWeb(Links.HOME+"reels/",false));
        line("Ваша коллекция",18,GOLD,true);
        button("Избранное",false,() -> showCollection(""));
        button("Открыть или сохранить ссылку",false,this::linkDialog);
        button("Сохранение фото и видео",false,this::showMedia);
        button("Настройки и приватность",false,this::showSettings);
        line("Без собственных сетевых запросов • Без рекламы приложения • Версия 1.0",13,MUTED,false);
    }
    private List<ResolveInfo> browserServices() {
        return getPackageManager().queryIntentServices(new Intent(CUSTOM_TABS), PackageManager.GET_RESOLVED_FILTER);
    }
    private void openWeb(String url, boolean ephemeral) {
        if (!unlocked) return;
        LinkedHashMap<String,Boolean> providers=new LinkedHashMap<>();
        PackageManager pm=getPackageManager();
        for (ResolveInfo service : browserServices()) {
            if (service.serviceInfo == null) continue;
            String pkg=service.serviceInfo.packageName;
            Intent check=new Intent(Intent.ACTION_VIEW,Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE).setPackage(pkg);
            if (check.resolveActivity(pm)==null) continue;
            boolean privateSupported=service.filter!=null && service.filter.hasCategory(EPHEMERAL);
            if (!ephemeral || privateSupported) providers.put(pkg, Boolean.TRUE);
        }
        if (providers.isEmpty() && ephemeral) {
            message("Приватный сеанс недоступен","Установленный браузер не подтверждает поддержку изолированных вкладок. Обычный сеанс не будет открыт вместо приватного. Обновите Chrome или другой совместимый браузер.");
            return;
        }
        Intent browserQuery=new Intent(Intent.ACTION_VIEW,Uri.parse("https://example.com/")).addCategory(Intent.CATEGORY_BROWSABLE);
        if (providers.isEmpty()) {
            for(ResolveInfo info:pm.queryIntentActivities(browserQuery,0)) {
                if(info.activityInfo!=null) providers.put(info.activityInfo.packageName,Boolean.FALSE);
            }
        }
        if (providers.isEmpty()) { message("Браузер не найден","Для открытия ленты нужен установленный браузер."); return; }
        ResolveInfo preferred=pm.resolveActivity(browserQuery,PackageManager.MATCH_DEFAULT_ONLY);
        String pkg=preferred!=null && preferred.activityInfo!=null ? preferred.activityInfo.packageName : "";
        if (providers.containsKey(pkg)) { launchBrowser(url,ephemeral,pkg,providers.get(pkg)); return; }
        List<String> packages=new ArrayList<>(providers.keySet());
        if(packages.size()==1) { String p=packages.get(0); launchBrowser(url,ephemeral,p,providers.get(p)); return; }
        String[] names=new String[packages.size()];
        for(int i=0;i<names.length;i++) {
            try { names[i]=pm.getApplicationLabel(pm.getApplicationInfo(packages.get(i),0)).toString(); }
            catch(Exception e) { names[i]=packages.get(i); }
        }
        new AlertDialog.Builder(this).setTitle("Выберите браузер").setItems(names,(d,i)->{
            String p=packages.get(i); launchBrowser(url,ephemeral,p,providers.get(p));
        }).setNegativeButton("Отмена",null).show();
    }
    private void launchBrowser(String url, boolean ephemeral, String pkg, boolean customTab) {
        if (ephemeral && !customTab) return;
        Intent intent=new Intent(Intent.ACTION_VIEW,Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE).setPackage(pkg);
        if(customTab) {
            Bundle extras=new Bundle(); extras.putBinder("android.support.customtabs.extra.SESSION",null);
            intent.putExtras(extras);
            intent.putExtra("android.support.customtabs.extra.TOOLBAR_COLOR",BG);
            intent.putExtra("androidx.browser.customtabs.extra.SHARE_STATE",1);
            intent.putExtra("android.support.customtabs.extra.ENABLE_URLBAR_HIDING",false);
            intent.putExtra("android.support.customtabs.extra.SEND_TO_EXTERNAL_HANDLER",false);
            if(ephemeral) intent.putExtra("androidx.browser.customtabs.extra.ENABLE_EPHEMERAL_BROWSING",true);
        }
        Runnable launch=()->{
            try { startActivity(intent); }
            catch(Exception e) { message("Не удалось открыть","Проверьте, что браузер работает и обновлён. При отсутствии сети браузер покажет собственное сообщение."); }
        };
        if(ephemeral) {
            new AlertDialog.Builder(this).setTitle("Приватный сеанс")
                .setMessage("Изолированные данные вкладки удаляются браузером при закрытии. Instagram всё равно видит запросы и может учитывать просмотры. При входе понадобится авторизация заново.")
                .setPositiveButton("Открыть", (d,w)->launch.run()).setNegativeButton("Отмена",null).show();
        } else if(!customTab) {
            new AlertDialog.Builder(this).setTitle("Обычный браузер")
                .setMessage("Этот браузер не поддерживает встроенную вкладку. Сеанс откроется отдельно, история может сохраняться.")
                .setPositiveButton("Открыть",(d,w)->launch.run()).setNegativeButton("Отмена",null).show();
        } else launch.run();
    }
    private EditText field(String hint, String text) {
        EditText e=new EditText(this); e.setHint(hint); e.setText(text); e.setTextColor(WHITE); e.setHintTextColor(MUTED);
        e.setSingleLine(true); e.setTextSize(16); e.setPadding(dp(12),dp(11),dp(12),dp(11));
        e.setBackground(rounded(PANEL,0xff424a54));
        return e;
    }
    private LinearLayout form() {
        LinearLayout box=new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20),dp(8),dp(20),dp(8)); return box;
    }
    private void linkDialog() {
        EditText input=field("Ссылка на публикацию или профиль","");
        LinearLayout box=form(); box.addView(input,new LinearLayout.LayoutParams(-1,-2));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Ссылка").setView(box)
            .setPositiveButton("Сохранить",null).setNeutralButton("Открыть",null).setNegativeButton("Отмена",null).create();
        dialog.setOnShowListener(v->{
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b->{
                String url=Links.canonical(input.getText().toString());
                if(url==null){ input.setError("Нужна HTTPS-ссылка Instagram");return; }
                dialog.dismiss(); bookmarkDialog(url,null);
            });
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(b->{
                String url=Links.canonical(input.getText().toString());
                if(url==null){input.setError("Нужна HTTPS-ссылка Instagram");return;}
                dialog.dismiss(); openWeb(url,false);
            });
        }); dialog.show();
    }
    private void processShare() {
        if(!unlocked || pendingShare==null) return;
        Intent incoming=pendingShare; pendingShare=null;
        String type=incoming.getType();
        if("text/plain".equals(type)){
            String url;
            try { url=Links.canonical(incoming.getStringExtra(Intent.EXTRA_TEXT)); }
            catch(Exception ex){ url=null; }
            if(url==null){message("Ссылка не принята","Можно сохранить HTTPS-ссылку на публикацию или профиль Instagram.");return;}
            bookmarkDialog(url,null);
        } else if(type!=null && (type.startsWith("image/")||type.startsWith("video/"))){
            try { Uri source=(Uri)incoming.getParcelableExtra(Intent.EXTRA_STREAM); prepareMedia(source,type); }
            catch(Exception ex){message("Файл не принят","Не удалось получить выбранный файл.");}
        }
    }
    private void bookmarkDialog(String url, JSONObject existing) {
        LinearLayout box=form();
        EditText title=field("Название",existing==null?"":existing.optString("title"));
        EditText author=field("Автор",existing==null?"":existing.optString("author"));
        EditText topic=field("Тема",existing==null?"":existing.optString("topic"));
        TextView address=line(box,url,13,MUTED,false); address.setTextIsSelectable(true);
        box.addView(title);box.addView(author);box.addView(topic);
        new AlertDialog.Builder(this).setTitle(existing==null?"Сохранить в избранное":"Редактировать")
            .setView(box).setPositiveButton("Сохранить",(d,w)->{
                try{
                    JSONArray all=store.read(), next=new JSONArray();
                    if(all.length()>=1000 && existing==null){message("Коллекция заполнена","Удалите ненужные ссылки (лимит 1000).");return;}
                    String old=existing==null?url:existing.optString("url");
                    for(int i=0;i<all.length();i++){
                        JSONObject item=all.getJSONObject(i);
                        if(!old.equals(item.optString("url"))) next.put(item);
                    }
                    JSONObject item=new JSONObject();
                    item.put("url",url);
                    item.put("title",trim(title.getText().toString(),160));
                    item.put("author",trim(author.getText().toString(),100));
                    item.put("topic",trim(topic.getText().toString(),100));
                    next.put(item); store.write(next);
                    showCollection("");
                    toast("Ссылка сохранена локально");
                }catch(Exception e){message("Не удалось сохранить","Локальное хранилище недоступно. Ранее сохранённые записи не будут автоматически удалены.");}
            }).setNegativeButton("Отмена",null).show();
    }
    private static String trim(String s,int max){s=s.trim();return s.length()>max?s.substring(0,max):s;}
    private void showCollection(String query) {
        if(!unlocked){showLocked();return;}
        currentPage=1; search=query; base(); line("Избранное",28,GOLD,true);
        button("← Главный экран",false,this::showHome);
        button("Добавить ссылку",true,this::linkDialog);
        EditText filter=field("Поиск по автору, теме, названию",query);page.addView(filter);
        LinearLayout list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);page.addView(list);
        renderCollection(list,query,0);
        filter.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int st,int c,int a){}
            public void onTextChanged(CharSequence s,int st,int before,int count){search=s.toString();renderCollection(list,search,0);}
            public void afterTextChanged(Editable e){}
        });
    }
    private void renderCollection(LinearLayout list,String query,int offset) {
        list.removeAllViews();
        try{
            JSONArray items=store.read(); List<JSONObject> sorted=new ArrayList<>();
            for(int i=0;i<items.length();i++) sorted.add(items.getJSONObject(i));
            sorted.sort((a,b)->(a.optString("topic")+" "+a.optString("author")+" "+a.optString("title")+" "+a.optString("url"))
                .compareToIgnoreCase(b.optString("topic")+" "+b.optString("author")+" "+b.optString("title")+" "+b.optString("url")));
            String q=query.toLowerCase(Locale.ROOT); int count=0;
            for(JSONObject item:sorted){
                String url=item.optString("url");
                String safe=Links.canonical(url); if(safe==null)continue;
                String label=item.optString("title"), author=item.optString("author"), topic=item.optString("topic");
                if(!(label+" "+author+" "+topic+" "+url).toLowerCase(Locale.ROOT).contains(q))continue;
                count++;
                if(count<=offset || count>offset+25)continue;
                LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(12),dp(10),dp(12),dp(10));card.setBackground(rounded(PANEL,0));
                LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(8),0,0);list.addView(card,p);
                line(card,label.isEmpty()?"Публикация / профиль":label,18,WHITE,true);
                if(!author.isEmpty()||!topic.isEmpty())line(card,author+(author.isEmpty()||topic.isEmpty()?"":" · ")+topic,14,GOLD,false);
                line(card,url,12,MUTED,false);
                button(card,"Открыть",true,()->openWeb(safe,false));
                button(card,"Открыть приватно",false,()->openWeb(safe,true));
                button(card,"Редактировать / удалить",false,()->new AlertDialog.Builder(this).setTitle("Действие")
                    .setItems(new String[]{"Редактировать","Удалить"},(d,w)->{if(w==0)bookmarkDialog(safe,item);else deleteBookmark(url);}).show());
            }
            if(count==0)line(list,items.length()==0?"Здесь пока нет сохранённых ссылок.":"Ничего не найдено.",16,MUTED,false);
            else {
                line(list,"Показано "+(offset+1)+"–"+Math.min(offset+25,count)+" из "+count,14,MUTED,false);
                if(offset>0)button(list,"Предыдущие",false,()->renderCollection(list,query,Math.max(0,offset-25)));
                if(offset+25<count)button(list,"Следующие",false,()->renderCollection(list,query,offset+25));
            }
        }catch(Exception e){line(list,"Не удалось прочитать зашифрованную коллекцию. Удаление возможно в настройках.",16,MUTED,false);}
    }
    private void deleteBookmark(String url) {
        new AlertDialog.Builder(this).setTitle("Удалить ссылку?").setMessage("Удаляется только запись в My-apk.")
            .setPositiveButton("Удалить",(d,w)->{
                try{JSONArray all=store.read(),next=new JSONArray();
                    for(int i=0;i<all.length();i++)if(!url.equals(all.getJSONObject(i).optString("url")))next.put(all.getJSONObject(i));
                    if(next.length()==0)store.clear();else store.write(next);showCollection(search);
                }catch(Exception e){message("Ошибка","Не удалось удалить запись.");}
            }).setNegativeButton("Отмена",null).show();
    }
    private void showMedia(){
        if(!unlocked)return;
        currentPage=2;base();line("Фото и видео",28,GOLD,true);
        button("← Главный экран",false,this::showHome);
        line("Из ленты",19,WHITE,true);
        line("Если Instagram предлагает загрузку или передачу самого файла, воспользуйтесь этой функцией. В меню Android «Поделиться» выберите My-apk. Ссылка на публикацию сохраняется в избранном, а не преобразуется в файл.",15,MUTED,false);
        button("Открыть ленту",true,()->openWeb(Links.HOME,false));
        line("Сохранить оригинальный файл",19,WHITE,true);
        line("Выберите доступное вам фото или видео через системный проводник. My-apk копирует байты без изменения и не добавляет водяных знаков. Уже имеющиеся отметки остаются в оригинале.",15,MUTED,false);
        button("Выбрать файл",false,()->{
            if(transferring)return;
            Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
            i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"image/*","video/*"});
            choosingFile=true;try{startActivityForResult(i,PICK_MEDIA);}catch(Exception e){choosingFile=false;message("Ошибка","Системный проводник недоступен.");}
        });
        line("Прямая ссылка на медиа",19,WHITE,true);
        line("Можно открыть уже полученную прямую HTTPS-ссылку CDN Instagram/Meta в браузере. Сам браузер определяет доступность загрузки и может сохранить URL в своей истории. My-apk не хранит ссылку с временными токенами.",15,MUTED,false);
        button("Открыть прямую ссылку",false,()->{
            EditText e=field("https://…cdninstagram.com/…","");
            LinearLayout box=form();box.addView(e);
            AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Прямая ссылка на файл").setView(box)
                .setPositiveButton("Открыть",null).setNegativeButton("Отмена",null).create();
            dialog.setOnShowListener(v -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b->{
                String url=Links.directMedia(e.getText().toString());
                if(url==null){e.setError("Допустим HTTPS-адрес файла с CDN Meta");return;}
                dialog.dismiss();openWeb(url,false);
            }));dialog.show();
        });
        line("Универсальное извлечение файлов из публикаций, закрытых аккаунтов и удаление водяных знаков не реализованы.",14,GOLD,false);
    }
    private void prepareMedia(Uri source,String mime){
        if(transferring || choosingFile){toast("Сначала завершите текущую операцию");return;}
        if(source==null || !"content".equals(source.getScheme()) || mime==null || !(mime.startsWith("image/")||mime.startsWith("video/"))){
            message("Файл не принят","Выберите уже доступный вам файл изображения или видео, не сетевую ссылку.");return;
        }
        mediaSource=source;mediaMime=mime;
        new AlertDialog.Builder(this).setTitle("Сохранить копию?")
            .setMessage("Файл будет сохранён без изменений. Выберите локальную папку «Загрузки» или другую папку через меню проводника. При выборе облачного диска его приложение может синхронизировать файл.")
            .setPositiveButton("Выбрать место",(d,w)->{
                Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(mediaMime);
                String ext=android.webkit.MimeTypeMap.getSingleton().getExtensionFromMimeType(mediaMime);
                i.putExtra(Intent.EXTRA_TITLE,"My-apk-media"+(ext==null?"":"."+ext));
                choosingFile=true;
                try{startActivityForResult(i,EXPORT_MEDIA);}catch(Exception e){choosingFile=false;mediaSource=null;message("Ошибка","Не удалось открыть выбор места сохранения.");}
            }).setNegativeButton("Отмена",(d,w)->{mediaSource=null;mediaMime=null;}).setOnCancelListener(d->{mediaSource=null;mediaMime=null;}).show();
    }
    private void copyMedia(Uri source,Uri dest){
        if(!"content".equals(dest.getScheme())||source.equals(dest)){message("Ошибка","Выберите другое место сохранения.");return;}
        transferring=true;mediaSource=null;mediaMime=null;
        toast("Сохранение файла…");
        new Thread(()->{
            boolean ok=false;
            try(InputStream in=getContentResolver().openInputStream(source);OutputStream out=getContentResolver().openOutputStream(dest,"wt")){
                if(in==null||out==null)throw new IllegalStateException();
                byte[] buffer=new byte[65536];long total=0;int n;
                while((n=in.read(buffer))!=-1){if(n==0)continue;total+=n;if(total>2147483648L)throw new IllegalStateException();out.write(buffer,0,n);}
                out.flush();ok=total>0;
            }catch(Exception ignored){ok=false;}
            if(!ok){try{DocumentsContract.deleteDocument(getContentResolver(),dest);}catch(Exception ignored){}}
            final boolean success=ok;
            runOnUiThread(()->{transferring=false;if(!isFinishing()&&unlocked)message(success?"Файл сохранён":"Не удалось сохранить",
                success?"Копия сохранена без добавления отметок.":"Сохранение не завершено; проверьте доступ к исходному файлу, свободное место и наличие неполной копии.");});
        },"user-media-copy").start();
    }
    private void showSettings(){
        if(!unlocked)return;
        currentPage=3;base();line("Настройки и приватность",26,GOLD,true);
        button("← Главный экран",false,this::showHome);
        line("Блокировка приложения",19,WHITE,true);
        line(lockEnabled()?"Включена. При возврате в приложение требуется системное подтверждение. Снимки экрана приложения заблокированы.":"Вы можете защищать вход системной блокировкой экрана; пароль Instagram приложение не получает.",15,MUTED,false);
        button(lockEnabled()?"Отключить блокировку":"Включить блокировку",false,()->{
            if(lockEnabled()){
                prefs.edit().putBoolean("lock",false).apply();
                getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);showSettings();
            }else authenticate(true);
        });
        line("Локальное хранение",19,WHITE,true);
        line("Только выбранные ссылки и введённые вами подписи. Коллекция зашифрована локальным ключом Android. Резервное копирование выключено.",15,MUTED,false);
        button("Удалить всю коллекцию",false,()->new AlertDialog.Builder(this).setTitle("Удалить всю коллекцию?")
            .setMessage("Все сохранённые ссылки и подписи, а также ключ шифрования будут удалены. Файлы и история браузера не затрагиваются.")
            .setPositiveButton("Удалить",(d,w)->{try{store.clear();toast("Коллекция удалена");}catch(Exception e){message("Ошибка","Не удалось завершить очистку.");}})
            .setNegativeButton("Отмена",null).show());
        line("Сетевые данные",19,WHITE,true);
        line("У My-apk нет разрешения INTERNET, трекеров, рекламных компонентов и фоновых сетевых служб. Обычная веб-вкладка использует данные браузера. Приватная вкладка изолирует их, но Instagram всё равно обрабатывает ваши запросы и может показывать рекламу.",15,MUTED,false);
        line("Версия 1.0 · Самостоятельный органайзер, не официальный клиент Instagram.",13,GOLD,false);
    }
    private void message(String title,String body){if(!isFinishing())new AlertDialog.Builder(this).setTitle(title).setMessage(body).setPositiveButton("Понятно",null).show();}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    @Override public void onBackPressed(){if(!unlocked||currentPage==0)super.onBackPressed();else showHome();}
}
