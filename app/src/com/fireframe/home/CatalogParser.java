package com.fireframe.home;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Parses catalog metadata only. No download pages, file hosters, or stream links are resolved. */
final class CatalogParser {
    static final class Movie {
        final String title, year, poster, page, source, genres;
        Movie(String title, String year, String poster, String page, String source, String genres) {
            this.title=title; this.year=year; this.poster=poster; this.page=page; this.source=source; this.genres=genres;
        }
        String key() { return title.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]", "") + ":" + year; }
    }
    static final int FLAGS=Pattern.CASE_INSENSITIVE|Pattern.DOTALL;
    static String attr(String tag, String name) {
        Matcher m=Pattern.compile("(?:^|\\s)"+Pattern.quote(name)+"\\s*=\\s*([\"'])(.*?)\\1", FLAGS).matcher(tag);
        return m.find()?text(m.group(2)):"";
    }
    static String text(String raw) {
        String value=raw.replaceAll("<[^>]+>", " ").replace("&amp;", "&").replace("&quot;", "\"")
                .replace("&apos;", "'").replace("&nbsp;", " ").replace("&ndash;", "–").replace("&rsquo;", "’");
        Matcher m=Pattern.compile("&#(x[0-9a-fA-F]+|[0-9]+);").matcher(value);
        StringBuffer out=new StringBuffer();
        while(m.find()) {
            try {
                String code=m.group(1);
                int point=Integer.parseInt(code.startsWith("x")?code.substring(1):code,code.startsWith("x")?16:10);
                m.appendReplacement(out,Matcher.quoteReplacement(new String(Character.toChars(point))));
            } catch(RuntimeException e) { m.appendReplacement(out,""); }
        }
        m.appendTail(out); return out.toString().replaceAll("\\s+", " ").trim();
    }
    static String between(String html,String tag,String css) {
        Matcher m=Pattern.compile("<"+tag+"\\b[^>]*class=[\"'][^\"']*\\b"+css+"\\b[^\"']*[\"'][^>]*>(.*?)</"+tag+">",FLAGS).matcher(html);
        return m.find()?text(m.group(1)):"";
    }
    static boolean excluded(String title) {
        return Pattern.compile("\\b(season|series|trailer|wwe|wrestling|full event)\\b",Pattern.CASE_INSENSITIVE).matcher(title).find();
    }
    static String year(String value) {
        Matcher m=Pattern.compile("\\b((?:19|20)\\d{2})\\b").matcher(value);
        return m.find()?m.group(1):"";
    }
    static List<Movie> parse(String html,String base,String source) {
        List<Movie> movies=new ArrayList<>();
        boolean four=source.equals("4KHDHub");
        String pattern=four?"<a\\b([^>]*class=[\"'][^\"']*\\bmovie-card\\b[^\"']*[\"'][^>]*)>(.*?)</a>"
                :"<li\\b[^>]*class=[\"'][^\"']*\\bthumb\\b[^\"']*[\"'][^>]*>(.*?)</li>";
        Matcher blocks=Pattern.compile(pattern,FLAGS).matcher(html);
        while(blocks.find()) {
            String body=four?blocks.group(2):blocks.group(1);
            String anchor=four?blocks.group(1):"";
            if(!four) { Matcher a=Pattern.compile("<a\\b([^>]*)>",FLAGS).matcher(body);if(!a.find())continue;anchor=a.group(1); }
            String href=attr(anchor,"href");
            Matcher image=Pattern.compile("<img\\b([^>]+)>",FLAGS).matcher(body);
            if(!image.find())continue;
            String imageTag=image.group(1),raw=attr(imageTag,"alt");
            String title=four?between(body,"h3","movie-card-title"):raw;
            if(title.isEmpty() || excluded(raw))continue;
            if(four?!href.contains("-movie-"):!raw.toLowerCase(Locale.ROOT).contains("full movie"))continue;
            String release;
            if(four) release=year(between(body,"p","movie-card-meta"));
            else { Matcher dated=Pattern.compile("\\(((?:19|20)\\d{2})\\)").matcher(raw);release=dated.find()?dated.group(1):""; }
            if(!four) title=title.replaceFirst("\\s*\\((?:19|20)\\d{2}\\).*", "").trim();
            String poster=attr(imageTag,"data-src");if(poster.isEmpty())poster=attr(imageTag,"src");
            String genres="";
            if(four) {
                Matcher tags=Pattern.compile("<span[^>]*class=[\"']movie-card-format[\"'][^>]*>(.*?)</span>",FLAGS).matcher(body);
                List<String> known=new ArrayList<>();
                while(tags.find()) {
                    String genre=text(tags.group(1));
                    if(genre.matches("Action|Adventure|Animation|Comedy|Crime|Documentary|Drama|Family|Fantasy|History|Horror|Mystery|Romance|Science Fiction|Thriller|War|Western")&&!known.contains(genre))known.add(genre);
                }
                for(String g:known)genres+=(genres.isEmpty()?"":" · ")+g;
            }
            try {
                URI page=new URI(base).resolve(href),art=new URI(base).resolve(poster);
                if(!"https".equals(page.getScheme()) || !"https".equals(art.getScheme()))continue;
                if(!"image.tmdb.org".equals(art.getHost())&&!"catimages.org".equals(art.getHost()))continue;
                movies.add(new Movie(title,release,art.toString(),page.toString(),source,genres));
            } catch(Exception ignored) { }
        }
        return movies;
    }
    /** Interleave listing order, not release-year order: old films can be newly added. */
    static List<Movie> merge(List<Movie> first,List<Movie> second,int limit) {
        Map<String,Movie> unique=new LinkedHashMap<>();
        for(int i=0;i<Math.max(first.size(),second.size());i++) {
            for(List<Movie> list:java.util.Arrays.asList(first,second)) {
                if(i>=list.size())continue;
                Movie m=list.get(i),old=unique.get(m.key());
                if(old==null)unique.put(m.key(),m);
                else if(!old.source.contains(m.source)) unique.put(m.key(),new Movie(old.title,old.year,old.poster,old.page,
                        old.source+" + "+m.source,old.genres.isEmpty()?m.genres:old.genres));
            }
        }
        List<Movie> out=new ArrayList<>(unique.values());
        return new ArrayList<>(out.subList(0,Math.min(limit,out.size())));
    }
}
