package com.fireframe.home;

import java.net.URI;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Extracts only the visible synopsis on an allowed catalog detail page. */
final class SynopsisParser {
    static boolean allowed(String address) {
        try {URI u=new URI(address);String host=u.getHost();return "https".equals(u.getScheme())&&host!=null
            &&(host.equals("4khdhub.one")||host.equals("hdhub4u.cl")||host.endsWith(".hdhub4u.cl"));}
        catch(Exception e){return false;}
    }
    static String parse(String html) {
        Matcher hd=Pattern.compile("<div\\b[^>]*class=[\"'][^\"']*\\bkno-rdesc\\b[^\"']*[\"'][^>]*>(.*?)</div>",CatalogParser.FLAGS).matcher(html);
        String raw="";
        if(hd.find()) raw=hd.group(1).replaceFirst("(?is)^\\s*<span\\b.*?</span>","");
        else {
            Matcher four=Pattern.compile("<p\\b[^>]*class=[\"']mt-4[\"'][^>]*>(.*?)</p>",CatalogParser.FLAGS).matcher(html);
            if(four.find())raw=four.group(1);
        }
        String value=CatalogParser.text(raw.replaceAll("(?is)<(script|style)\\b[^>]*>.*?</\\1>",""));
        return value.length()>900?value.substring(0,897)+"…":value;
    }
}
