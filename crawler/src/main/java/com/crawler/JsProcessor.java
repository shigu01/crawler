package com.crawler;

import org.jsoup.nodes.Document;

public class JsProcessor extends BaseProcessor {

    public JsProcessor() {
        super("js");
    }

    @Override
    protected String getSelector() {
        return "script[src]";
    }

    @Override
    protected String getUrlAttribute() {
        return "src";
    }

    @Override
    protected String getFilePrefix() {
        return "script_";
    }

    @Override
    protected String getExtension(String url) {
        return ".js";
    }

    @Override
    protected void postProcess(Document doc) {
        //doc.select("script").remove();
        doc.select("a[onclick]").removeAttr("onclick");
    }
    
}