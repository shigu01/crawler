package com.crawler;

public class ImageProcessor extends BaseProcessor {

    public ImageProcessor() {
        super("images");
    }

    @Override
    protected String getSelector() {
        return "img";
    }

    @Override
    protected String getUrlAttribute() {
        return "src";
    }

    @Override
    protected String getFilePrefix() {
        return "image_";
    }

    @Override
    protected String getExtension(String url) {
        return FileExtention.IdentifyFileExtention(url);
    }
}