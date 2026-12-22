package ro.leo.visual;

import android.view.KeyEvent;

/** One discrete action per complete, uncanceled key press. */
final class KeyRelease {
    private int key = -1;
    private int device, scan;
    private long down;
    private long completedDown = Long.MIN_VALUE;
    private int completedKey, completedDevice, completedScan;
    boolean accept(KeyEvent event) {
        if(event.getAction()==KeyEvent.ACTION_DOWN) {
            if(event.getRepeatCount()==0) {
                key=event.getKeyCode();
                down=event.getDownTime();
                device=event.getDeviceId();
                scan=event.getScanCode();
            }
            return false;
        }
        if(event.getAction()!=KeyEvent.ACTION_UP || event.getKeyCode()!=key
                || event.getDeviceId()!=device || event.getScanCode()!=scan)return false;
        boolean accepted=event.getDownTime()==down && !event.isCanceled()
                && (down!=completedDown || key!=completedKey || device!=completedDevice || scan!=completedScan);
        if(accepted) {
            completedDown=down;
            completedKey=key;
            completedDevice=device;
            completedScan=scan;
        }
        reset();
        return accepted;
    }
    void reset(){key=-1;down=0;}
}
