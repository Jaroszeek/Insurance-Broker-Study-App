#!/bin/bash
# Capture all app screens in the current theme into docs/screenshots/<theme>/ (emulator must be running).
export MSYS_NO_PATHCONV=1
T=${1:-light}; D="docs/screenshots/$T"; mkdir -p "$D"
U=scripts/ui.sh
w() { sleep ${1:-2}; }
adb shell am force-stop pl.brokerstudy.app; adb shell am start -n pl.brokerstudy.app/.MainActivity >/dev/null; w 4
$U shot "$D/01_start.png"
$U tap "Działy"; w; $U shot "$D/02_dzialy.png"
$U tap "Start"; w; $U tap "Zacznij naukę" || $U tap "Kontynuuj naukę"; w 3; $U shot "$D/03_nauka_pytanie.png"
adb shell input swipe 540 1700 540 1100 300; w 1
$U tap "$(adb shell uiautomator dump /sdcard/ui.xml >/dev/null; adb shell cat /sdcard/ui.xml | grep -o 'text="[^"]*"' | sed -n '6p' | cut -d'"' -f2)" ; w 2
$U shot "$D/04_nauka_wynik.png"
adb shell input swipe 540 1900 540 600 300; w 1; $U shot "$D/05_nauka_wyjasnienie.png"
adb shell input swipe 540 1900 540 400 300; w 1; $U shot "$D/06_nauka_przepisy.png"
adb shell input keyevent BACK; w
$U tap "Powtórki"; w; $U shot "$D/07_powtorki.png"
$U tap "Egzamin"; w; $U shot "$D/08_egzamin_wybor.png"
$U tap "Rozpocznij egzamin losowy"; w 3
$U tap "Oznacz pytanie, aby do niego wrócić"; w 1; $U shot "$D/09_egzamin_pytanie.png"
$U tap "Lista"; w; $U shot "$D/10_egzamin_lista.png"
$U tap "Zakończ egzamin"; w 1; $U shot "$D/11_egzamin_zakoncz.png"
$U tap "Zakończ"; w 3; $U shot "$D/12_egzamin_wynik.png"
adb shell input swipe 540 1900 540 500 300; w 1; $U shot "$D/13_egzamin_bledy.png"
$U tapre "Pytanie [0-9]+ · "; w 2; $U shot "$D/14_egzamin_omowienie.png"
adb shell input keyevent BACK; w; adb shell input keyevent BACK; w
$U tap "O aplikacji"; w; $U shot "$D/15_o_aplikacji.png"
adb shell input swipe 540 1900 540 500 300; w 1; $U shot "$D/16_o_aplikacji_2.png"
ls "$D" | wc -l
