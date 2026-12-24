# EG.Train Privacy Policy

EG.Train is an offline Egyptian National Railways timetable app.

## Data collection
EG.Train does not collect, store, or share any personal information. The app requires no account and contains no advertising. It sends anonymous usage statistics (see Network use) so the developer can see how many people use the app, on which phones, and which station pairs they look up.

## Network use
- The app's built-in timetable works fully offline.
- If you use the optional "refresh" feature, the app downloads a static timetable data file from a GitHub repository (raw.githubusercontent.com). No personal data is sent with this request.
- The app checks the same repository for a newer app version. If one exists and you tap the update button, the app downloads the new app file from that repository and asks Android to install it. No personal data is sent with these requests.
- When the app opens and the device is online, it sends small anonymous requests to a privacy-focused analytics service (GoatCounter, egtrain.goatcounter.com) so the developer can count installs, app opens, which app version and Android version is in use, and how long the app stays open in rough buckets (under 15 seconds, 15-30 seconds, 30-60 seconds, 1-3 minutes, 3-10 minutes, 10-30 minutes, 30 minutes or more). When you look up a station pair, the two station names go to this service as well, so the developer can see which routes are searched. It contains no name, account, email, phone number or advertising ID, and sets no cookies. The app does make one random id on the device the first time it runs and keeps it in the app's own storage; once a day it sends that id to the counter together with the phone model, so the developer can count distinct devices. Separately, the app asks ipwho.is for the network's region and counts it under its own name; that region is where the internet connection exits, not where the phone is, so it is never presented as the device's governorate. The id is not the Android device id and is not derived from the phone: a reinstall makes a new one, and it cannot be traced back to a person. The service sees the request like any web server does (network address and app browser string) and derives a short-lived anonymous hash from them for counting unique users; it does not store your IP address. If the request fails, the app ignores it. The app stores one local marker so the install is counted only once.
- When the app opens, and once for each station pair you look up, it also sends anonymous statistics to Google Analytics (the app's own Firebase project, eg-train) through the Measurement Protocol: device model, Android version, app version, and the two station names you searched. The network region comes from an IP lookup through ipwho.is; it is the location of the network exit, not of the phone, and it is labelled as such. The IP address itself is never stored on the phone and never sent anywhere else. It carries no name, account, email, phone number, precise location, advertising ID or any identifier you could be recognised by, and it is used only to count usage. Google receives it as the data processor for that Firebase project.
- A few times a day, when the device has a connection, a small background job reads the same version file from the repository to see whether a new app version exists. If so, the app shows one local notification on your device. No personal data is sent. You can turn these notifications off in Android settings.
- The app also registers with Firebase Cloud Messaging (the app's own Firebase project, eg-train) so the developer can send an update notice to everyone who installed it. Google receives an installation token for that purpose; it carries no name, account or phone number. The app does not use it for anything else.

## Data stored on your device
The app stores only the timetable data, your last selected line and the local install marker on your device. You can remove them at any time by clearing the app's storage or uninstalling the app.

## Contact
For questions about this policy, contact: eslammabdelqaderr@gmail.com
