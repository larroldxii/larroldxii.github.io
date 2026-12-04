# Bio Editor (Android app)

This branch holds the Android app for editing the bio site. It isn't part of the website.
The app opens the site editor (biolinks.l4rxilabs.xyz/edit, also larroldxii.github.io/edit) full screen, so editor updates on the site
show up in the app without reinstalling.

Pushing to this branch builds the APK on GitHub and publishes it at:
https://github.com/larroldxii/larroldxii.github.io/releases/download/app/BioEditor.apk

The APK is signed with `android/app/bioeditor.keystore`, so each new version installs over the old one
and keeps the editor's access key. The key is public in this repo, so only install the app from the link above.
