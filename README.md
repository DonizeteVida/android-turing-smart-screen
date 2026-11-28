# Setup
## Enable emulator USB feature
https://tommie.github.io/a/2024/05/android-emulator-usb

```sh
emulator @DeviceForUsb \
  -usb-passthrough vendorid=0x1a86,productid=0x5722 \
  -usb-passthrough vendorid=0x0951,productid=0x1666 \
  -no-snapshot \
  -writable-system
```

```sh
adb root
adb remount -R
adb wait-for-device
adb root
adb remount -R
adb shell "echo '<permissions><feature name=\"android.hardware.usb.host\"/></permissions>' > /system/etc/permissions/android.hardware.usb.host.xml" && \
adb reboot
```

```sh
adb shell pm list features | grep usb
```

## Fix permissions

```sh
# ID 1a86:5722 QinHeng Electronics UsbMonitor
sudo tee /etc/udev/rules.d/99-turing-usb.rules <<'EOF'
SUBSYSTEM=="usb", ATTR{idVendor}=="1a86", ATTR{idProduct}=="5722", MODE="0666", TAG+="uaccess"
EOF
```

```sh
# ID 0951:1666 Kingston Technology DataTraveler 100 G3/G4/SE9 G2/50 Kyson
sudo tee /etc/udev/rules.d/99-kingston-usb.rules <<'EOF'
SUBSYSTEM=="usb", ATTR{idVendor}=="0951", ATTR{idProduct}=="1666", MODE="0666", TAG+="uaccess"
EOF
```

```sh
sudo udevadm control --reload-rules && sudo udevadm trigger
```
