interface Switchable {
    void turnOn();
    void turnOff();
    boolean isOn();
}

abstract class Device implements Switchable {
    protected final String name;
    private boolean on = false;

    protected Device(String name) {
        this.name = name;
    }

    @Override
    public final void turnOn() {
        if (on) return;
        on = true;
        onTurnedOn();
    }

    @Override
    public final void turnOff() {
        if (!on) return;
        on = false;
        onTurnedOff();
    }

    @Override
    public boolean isOn() {
        return on;
    }

    protected abstract void onTurnedOn();
    protected abstract void onTurnedOff();
}

class Lamp extends Device {
    public Lamp() { super("Light"); }
    protected void onTurnedOn()  { System.out.println(name + ": on"); }
    protected void onTurnedOff() { System.out.println(name + ": off"); }
}

class Fan extends Device {
    public Fan() { super("Fan"); }
    protected void onTurnedOn()  { System.out.println(name + ": starting to spin"); }
    protected void onTurnedOff() { System.out.println(name + ": stopped spinning"); }
}

class Television extends Device {
    public Television() { super("TV"); }
    protected void onTurnedOn()  { System.out.println(name + ": displaying VTV1 channel"); }
    protected void onTurnedOff() { System.out.println(name + ": black screen"); }
}

class Button {
    private Switchable device;

    public Button(Switchable device) {
        this.device = device;
    }

    public void setDevice(Switchable device) {
        this.device = device;
    }

    public void press() {
        if (device.isOn()) {
            device.turnOff();
        } else {
            device.turnOn();
        }
    }
}

public class Main {
    public static void main(String[] args) {
        Button button = new Button(new Lamp());
        button.press();
        button.press();

        button.setDevice(new Fan());
        button.press();

        Switchable[] devices = { new Lamp(), new Fan(), new Television() };
        for (Switchable d : devices) {
            new Button(d).press();
        }
    }
}
