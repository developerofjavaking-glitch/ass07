package raigen.audiovoicechanger.backgrod;

import android.os.ParcelFileDescriptor;

interface IShizukuAudioService {
    void destroy();
    int getUid();
    String startInject(in ParcelFileDescriptor readFd, int rate, int channels, int mode, int micPolicy);
    void stopInject();
}
