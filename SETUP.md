# SweetStop setup

Covers the pay button in Swiggy, Zomato, Blinkit, Zepto and Instamart while there's a sweet in the cart.
Dark chocolate is allowed. It has no internet permission. It only sends text messages (normal SMS charges apply).

## 1. Install (Android 8 or newer)
Installing by USB cable from a computer is the more dependable way. In India, Google Play Protect may block
apps that use the accessibility permission when they're opened from a browser, WhatsApp or a file manager.

1. On the phone: Settings > About phone > tap Build number 7 times. Then Developer options > USB debugging on.
2. On the computer: install Google's "SDK Platform Tools", connect the phone, and run `adb install SweetStop.apk` (build it first: see [README.md](README.md)).
3. Turn USB debugging off again.

Don't switch Play Protect off to get this installed.

## 2. Turn on
1. Open SweetStop and tap **Turn on cart checking**, then switch SweetStop on.
   If Android says "Restricted setting": App info for SweetStop > three dots > Allow restricted settings, then try again.
2. Tap **Allow text messages**.
3. Enter your name and the two phone numbers. Tell both people first, then tap **Test replies** and ask each of them
   to reply YES. The page shows **working** next to each number once their reply arrives.
   If a reply shows in your messages but not in SweetStop, it came as an RCS chat. Turn RCS chats off in Google Messages
   (your picture > Messages settings > RCS chats), then test again.

## 3. Practise before locking
In practice mode it blocks sweets but messages nobody. In each app, without paying:
- add a sweet and open the cart: the pay button should be covered
- remove it: the cover should go away
- add dark chocolate or a normal meal: nothing should happen

## 4. Lock
Tap **Lock SweetStop**. At least one contact must have passed the reply test. Messages are real from now on, with at most
one blocked-sweet message every 30 minutes.

- **To have a sweet:** tap **Ask to allow a sweet**, or **Ask to allow** on the cover. If either contact replies YES by SMS
  within an hour, sweets are allowed for 15 minutes from the moment the reply arrives.
- **To change settings:** tap **Ask to change settings**. A contact must reply UNLOCK. Both get a text when it opens.
- You can ask again after 15 minutes, or an hour after a NO.

## Known limits
- A sweet low down in a long cart is only noticed once it has been on screen.
- Swiggy's food cart is read from a picture on the phone (never saved). After removing a sweet there, go back and open the cart again. Needs Android 11 or newer.
- Ordering in a browser or on another phone isn't covered.
- If the cover stays after removing a sweet, go back and open the cart again.
- Replies must be SMS. RCS chats, iMessage and WhatsApp replies are not seen.
- If neither contact can reply, sweets stay blocked and settings stay locked.
- Switching it off sends a message. Uninstalling or force-stopping it may not.
- Some banking apps refuse to run while an app like this has accessibility access.
- It can't work on iPhone.
