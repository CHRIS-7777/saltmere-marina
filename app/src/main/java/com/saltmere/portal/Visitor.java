package com.saltmere.portal;

/** Server-side state for one browser. */
public class Visitor {
    final String id;
    final String formToken;
    volatile Long memberId;
    volatile String flash;
    volatile String flashKind;
    volatile String recoverEmail;
    volatile String recoverCode;
    volatile int recoverTries;
    volatile boolean recoverVerified;
    volatile long touched = System.currentTimeMillis();

    Visitor(String id, String formToken) { this.id = id; this.formToken = formToken; }

    void say(String kind, String text) { flashKind = kind; flash = text; }
}
