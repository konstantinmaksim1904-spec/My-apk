package com.example.myapk;
public final class LinksTest {
    private static void eq(String expected,String actual){
        if(expected==null?actual!=null:!expected.equals(actual))throw new AssertionError("expected="+expected+" actual="+actual);
    }
    public static void main(String[] args){
        eq("https://www.instagram.com/p/Example123/", Links.canonical("https://instagram.com/p/Example123/?igsh=secret"));
        eq("https://www.instagram.com/reel/A_B-9/", Links.canonical("Ссылка https://www.instagram.com/reel/A_B-9/?utm_source=x"));
        eq("https://www.instagram.com/name.123/", Links.canonical("https://www.instagram.com/name.123"));
        eq("https://www.instagram.com/", Links.canonical("https://instagram.com"));
        eq(null, Links.canonical("http://instagram.com/p/x"));
        eq(null, Links.canonical("https://instagram.com.evil.example/p/x/"));
        eq(null, Links.canonical("https://evil.example@instagram.com/p/x/"));
        eq(null, Links.canonical("https://instagram.com:444/p/x/"));
        eq(null, Links.canonical("https://instagram.com/p/%2e%2e/"));
        eq(null, Links.canonical("https://instagram.com/p/../"));
        eq(null, Links.canonical("https://instagram.com//evil.example"));
        eq(null, Links.canonical("javascript:alert(1)"));
        eq(null, Links.directMedia("https://cdninstagram.com.evil.example/a.mp4"));
        eq(null, Links.directMedia("https://cdninstagram.com/a.apk"));
        eq(null, Links.directMedia("https://user@cdninstagram.com/a.jpg"));
        eq("https://scontent.cdninstagram.com/a.mp4?token=abc", Links.directMedia("https://scontent.cdninstagram.com/a.mp4?token=abc"));
        System.out.println("16 link validation tests passed");
    }
}
