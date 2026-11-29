package com.duckcraftian.upf.fe.script;

public class Process {

    private int script, cursor;
    private Routine endCallback, idleCallback;

    private Process parent, child, next, prev;

    private int rootIndex;
    private int SleepTime, mark, flags, lockCount, name;

    public int getScript() {
        return script;
    }

    public void setScript(int script) {
        this.script = script;
    }

    public int getCursor() {
        return cursor;
    }

    public void setCursor(int cursor) {
        this.cursor = cursor;
    }

    public Routine getEndCallback() {
        return endCallback;
    }

    public void setEndCallback(Routine endCallback) {
        this.endCallback = endCallback;
    }

    public Routine getIdleCallback() {
        return idleCallback;
    }

    public void setIdleCallback(Routine idleCallback) {
        this.idleCallback = idleCallback;
    }

    public Process getParent() {
        return parent;
    }

    public void setParent(Process parent) {
        this.parent = parent;
    }

    public Process getChild() {
        return child;
    }

    public void setChild(Process child) {
        this.child = child;
    }

    public Process getNext() {
        return next;
    }

    public void setNext(Process next) {
        this.next = next;
    }

    public Process getPrev() {
        return prev;
    }

    public void setPrev(Process prev) {
        this.prev = prev;
    }

    public int getRootIndex() {
        return rootIndex;
    }

    public void setRootIndex(int rootIndex) {
        this.rootIndex = rootIndex;
    }

    public int getSleepTime() {
        return SleepTime;
    }

    public void setSleepTime(int sleepTime) {
        SleepTime = sleepTime;
    }

    public int getMark() {
        return mark;
    }

    public void setMark(int mark) {
        this.mark = mark;
    }

    public int getFlags() {
        return flags;
    }

    public void setFlags(int flags) {
        this.flags = flags;
    }

    public int getLockCount() {
        return lockCount;
    }

    public void setLockCount(int lockCount) {
        this.lockCount = lockCount;
    }

    public int getName() {
        return name;
    }

    public void setName(int name) {
        this.name = name;
    }
}