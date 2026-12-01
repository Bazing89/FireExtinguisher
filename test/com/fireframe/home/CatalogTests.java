package com.fireframe.home;

public class CatalogTests {
    static void check(String name, boolean ok) {if(!ok)throw new AssertionError(name);}
    static String four(String title,String page,String year) {
        return "<a href='/"+page+"' class='movie-card'><img src='https://image.tmdb.org/t/p/w342/a.jpg' alt='"+title+"'>"
            +"<span class='movie-card-format'>Drama</span><h3 class='movie-card-title'>"+title+"</h3><p class='movie-card-meta'>"+year+"</p></a>";
    }
    static String hd(String title) {
        return "<li class='thumb col-md-2'><a href='/sample-full-movie/'><img src='https://image.tmdb.org/t/p/w342/a.jpg' alt='"+title+"'></a></li>";
    }
    public static void main(String[] args) {
        java.util.List<CatalogParser.Movie> first=CatalogParser.parse(hd("A &amp; B (2026) WEB-DL | Full Movie"),"https://example.test/","HDHub");
        check("HD title and year",first.size()==1&&first.get(0).title.equals("A & B")&&first.get(0).year.equals("2026"));
        java.util.List<CatalogParser.Movie> second=CatalogParser.parse(four("A &amp; B","a-movie-1/","2026"),"https://example.test/","4KHDHub");
        check("Numeric movie title is not its release year",CatalogParser.parse(hd("1917 (2019) | Full Movie"),"https://example.test/","HDHub").get(0).year.equals("2019"));
        check("4k genres",second.size()==1&&second.get(0).genres.equals("Drama"));
        java.util.List<CatalogParser.Movie> merged=CatalogParser.merge(first,second,5);
        check("Duplicate combines sources and richer metadata",merged.size()==1&&merged.get(0).source.equals("HDHub + 4KHDHub")&&merged.get(0).genres.equals("Drama"));
        String rejected=hd("A Show (Season 1) | Full Movie")+hd("A Film (2026) Trailer | Full Movie")+four("WWE Event","event-movie-1/","2026");
        check("Series trailers and events filtered",CatalogParser.parse(rejected,"https://example.test/","HDHub").isEmpty());
        check("Wrestling filtered from 4k",CatalogParser.parse(four("WWE Event","event-movie-1/","2026"),"https://example.test/","4KHDHub").isEmpty());
        check("Unknown markup safe",CatalogParser.parse("<html>temporarily unavailable</html>","https://example.test/","HDHub").isEmpty());
        check("Unexpected image hosts ignored",CatalogParser.parse(hd("Film (2026) | Full Movie").replace("image.tmdb.org","tracker.example"),"https://example.test/","HDHub").isEmpty());
        check("Non-https ignored",CatalogParser.parse(hd("Film (2026) | Full Movie").replace("https://image", "http://image"),"https://example.test/","HDHub").isEmpty());
        check("Entity decoding",CatalogParser.text("A &#038; B &#x2019;").equals("A & B ’"));
        StringBuilder many=new StringBuilder();for(int i=0;i<9;i++)many.append(four("Film "+i,"film-movie-"+i+"/","2026"));
        check("Exactly five maximum",CatalogParser.merge(CatalogParser.parse(many.toString(),"https://example.test/","4KHDHub"),first,5).size()==5);
        check("Publication order retained even for old films",CatalogParser.parse(four("Old Film","old-movie-1/","1991"),"https://example.test/","4KHDHub").get(0).year.equals("1991"));
        check("Synopsis ignores review and title label",SynopsisParser.parse("<div class='kno-rdesc'><span><em>Film (2026): </em></span>A story &amp; adventure.</div><div class='kno-rdesc'>Review</div>").equals("A story & adventure."));
        check("4k visible synopsis",SynopsisParser.parse("<p class='mt-4'>A family reunion.</p>").equals("A family reunion."));
        check("No invented synopsis from SEO",SynopsisParser.parse("<meta name='description' content='Download Film'>").isEmpty());
        check("Metadata domain restricted",SynopsisParser.allowed("https://new17.hdhub4u.cl/film/")&&!SynopsisParser.allowed("https://hdhub4u.cl.evil.test/film/")&&!SynopsisParser.allowed("http://4khdhub.one/film/"));
        System.out.println("Catalog checks passed");
    }
}
