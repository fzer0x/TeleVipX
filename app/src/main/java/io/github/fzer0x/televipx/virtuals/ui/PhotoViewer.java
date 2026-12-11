package io.github.fzer0x.televipx.virtuals.ui;

import android.app.Activity;
import android.view.View;

import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.virtuals.messenger.ImageReceiver;
import io.github.fzer0x.televipx.virtuals.messenger.MessageObject;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class PhotoViewer {

    Object photoViewer;

    public PhotoViewer(Object photoViewer){
        this.photoViewer = photoViewer;
    }

    public static PhotoViewer getInstance(){
        return new PhotoViewer(ReflectHelper.callStaticMethod(ClassLoad.getClass(ClassNames.PHOTO_VIEWER), Obfuscate.getMethodName("PhotoViewer", "getInstance")));
    }

    public void setParentActivity(Activity activity){
        String method = Obfuscate.getMethodName("PhotoViewer", "setParentActivity");
        try {
            ReflectHelper.callMethod(photoViewer, method, activity);
        } catch (Throwable ignored) {
            ReflectHelper.callMethod(photoViewer, method, activity, null, null);
        }
    }

    public void openPhoto(MessageObject messageObject, long l, long l2, long l3, PhotoViewerProvider provider, boolean b){
        String method = Obfuscate.getMethodName("PhotoViewer", "openPhoto");
        try {
            ReflectHelper.callMethod(photoViewer, method, messageObject.getMessageObject(), l, l2, l3, provider.getPhotoViewerProvider(), b);
        } catch (Throwable ignored) {
            ReflectHelper.callMethod(photoViewer, method, messageObject.getMessageObject(), null, l, l2, l3, provider.getPhotoViewerProvider());
        }
    }

    public View getGalleryButton(){
        return (View) ReflectHelper.getObjectField(photoViewer,  Obfuscate.getFieldName("PhotoViewer", "galleryButton"));
    }

    public static class PhotoViewerProvider {
        Object photoViewerProvider;

        public PhotoViewerProvider(Object photoViewer) {
            photoViewerProvider = photoViewer;
        }

        public PlaceProviderObject getPlaceForPhoto(MessageObject messageObject, Object fileLocation, int index, boolean needPreview, boolean closing) {
            return new PlaceProviderObject(ReflectHelper.callMethod(photoViewerProvider,  Obfuscate.getMethodName("PhotoViewer$PhotoViewerProvider", "getPlaceForPhoto"), messageObject.getMessageObject(), fileLocation, index, needPreview, closing));
        }

        public Object getPhotoViewerProvider() {
            return photoViewerProvider;
        }

    }

    public static class PlaceProviderObject {
        Object placeProviderObject;

        public PlaceProviderObject(Object placeProvider) {
            placeProviderObject = placeProvider;
        }

        public ImageReceiver getImageReceiver() {
            return new ImageReceiver(ReflectHelper.getObjectField(placeProviderObject,  Obfuscate.getFieldName("PhotoViewer$PlaceProviderObject", "imageReceiver")));
        }

    }

}
