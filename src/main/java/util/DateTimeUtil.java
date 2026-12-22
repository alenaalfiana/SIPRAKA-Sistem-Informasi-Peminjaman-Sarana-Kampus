package util;

import javax.swing.JSpinner;
import javax.swing.SpinnerDateModel;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;

/**
 * Helper format tanggal/waktu dan komponen pemilih tanggal Swing.
 */
public final class DateTimeUtil {

    public static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    private DateTimeUtil() {
    }

    public static String format(LocalDateTime dt) {
        return dt == null ? "-" : dt.format(DISPLAY_FMT);
    }

    public static JSpinner createDateTimeSpinner(LocalDateTime initial) {
        Date initDate = Date.from(initial.atZone(ZoneId.systemDefault()).toInstant());
        SpinnerDateModel model = new SpinnerDateModel(initDate, null, null, java.util.Calendar.MINUTE);
        JSpinner spinner = new JSpinner(model);
        JSpinner.DateEditor editor = new JSpinner.DateEditor(spinner, "dd-MM-yyyy HH:mm");
        spinner.setEditor(editor);
        spinner.setFont(UIStyle.FONT_BODY);
        return spinner;
    }

    public static LocalDateTime fromSpinner(JSpinner spinner) {
        Date d = (Date) spinner.getValue();
        return LocalDateTime.ofInstant(d.toInstant(), ZoneId.systemDefault()).withSecond(0).withNano(0);
    }

    public static void setSpinner(JSpinner spinner, LocalDateTime value) {
        if (value != null) {
            spinner.setValue(Date.from(value.atZone(ZoneId.systemDefault()).toInstant()));
        }
    }
}

