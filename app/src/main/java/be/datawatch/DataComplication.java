package be.datawatch;

import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.os.RemoteException;
import androidx.wear.watchface.complications.data.*;
import androidx.wear.watchface.complications.datasource.*;

/** Vak op de wijzerplaat: toont Data AAN/UIT en schakelt bij een tik. */
public class DataComplication extends ComplicationDataSourceService {
    @Override public void onComplicationRequest(ComplicationRequest request, ComplicationRequestListener listener) {
        boolean on = getSharedPreferences("s", 0).getBoolean("on", false);
        try { listener.onComplicationData(build(request.getComplicationType(), on)); }
        catch (RemoteException ignored) {}
    }
    @Override public ComplicationData getPreviewData(ComplicationType type) { return build(type, true); }

    ComplicationData build(ComplicationType type, boolean on) {
        ComplicationText text = new PlainComplicationText.Builder(on ? "AAN" : "UIT").build();
        ComplicationText long_ = new PlainComplicationText.Builder(on ? "Data aan" : "Data uit").build();
        MonochromaticImage image = new MonochromaticImage.Builder(Icon.createWithResource(this, R.drawable.ic_arrows)).build();
        PendingIntent tap = PendingIntent.getActivity(this, 2,
            new Intent(this, Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE);
        if (type == ComplicationType.RANGED_VALUE)
            return new RangedValueComplicationData.Builder(on ? 1f : 0f, 0f, 1f, long_)
                .setText(text).setMonochromaticImage(image).setTapAction(tap).build();
        if (type == ComplicationType.SHORT_TEXT)
            return new ShortTextComplicationData.Builder(text, long_).setMonochromaticImage(image).setTapAction(tap).build();
        if (type == ComplicationType.LONG_TEXT)
            return new LongTextComplicationData.Builder(long_, long_).setMonochromaticImage(image).setTapAction(tap).build();
        if (type == ComplicationType.MONOCHROMATIC_IMAGE)
            return new MonochromaticImageComplicationData.Builder(image, long_).setTapAction(tap).build();
        return null;
    }
    static void refresh(Context c) {
        ComplicationDataSourceUpdateRequester.create(c, new ComponentName(c, DataComplication.class)).requestUpdateAll();
    }
}
