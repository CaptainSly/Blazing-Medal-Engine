package com.duckcraftian.upf.fe.script;

import org.tinylog.Logger;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static com.duckcraftian.upf.fe.FireEmblem.*;
import static com.duckcraftian.upf.system.DataTypeHelper.s16LE;
import static com.duckcraftian.upf.system.DataTypeHelper.u32LE;

public class ScriptVM {

    public static final int PROC_COUNT = 64;
    public static final int ROOT_COUNT = 8;

    public static final int CMD_SIZE = 8;

    public static final int OP_END = 0x00;
    public static final int OP_LABEL = 0x0B;

    public static final int FLAG_ENDED = 1;
    public static final int FLAG_BLOCKS_PARENT = 2;
    public static final int FLAG_UNREAD = 4;
    public static final int FLAG_STARTING = 8;

    public static final OpHandler[] handlers = new OpHandler[26];
    public static final Process[] pool = new Process[64];
    public static final Process[] freeList = new Process[64];

    private static Process[] roots = new Process[8];
    private static TreeMap<Integer, Routine> routines = new TreeMap<>();
    private static TreeMap<Integer, byte[]> scripts = new TreeMap<>();
    private static Set<Integer> warned = new HashSet<>();

    private static Routine missing = (proc, arg) -> 0;

    private static int freeHead;

    public static void init() {
        for (int i = 0; i < PROC_COUNT; i++) {
            pool[i] = new Process();
            freeList[i] = pool[i];
        }

        freeHead = 0;

        for (int i = 0; i < ROOT_COUNT; i++) {
            roots[i] = null;
        }

        registerHandlers();
    }

    public static Process allocate() {
        Process proc = freeList[freeHead];
        freeHead += 1;
        return proc;
    }

    public static void free(Process proc) {
        freeHead -= 1;
        freeList[freeHead] = proc;
    }

    public static Process create(int script) {
        Process proc = allocate();

        proc.setScript(script);
        proc.setCursor(script);
        proc.setEndCallback(null);
        proc.setIdleCallback(null);
        proc.setParent(null);
        proc.setChild(null);
        proc.setNext(null);
        proc.setPrev(null);
        proc.setSleepTime(0);
        proc.setMark(0);
        proc.setLockCount(0);
        proc.setFlags(FLAG_STARTING);

        return proc;
    }

    public static Process finishStart(Process process) {
        runScript(process);
        process.setFlags(process.getFlags() & ~FLAG_STARTING);
        return process;
    }

    public static Process startRoot(int script, int rootIndex) {
        Process proc = create(script);
        insertRoot(proc, rootIndex);
        return finishStart(proc);
    }

    public static Process startChild(int script, Process parent) {
        Process proc = create(script);
        insertChild(proc, parent);
        return finishStart(proc);
    }

    public static Process startBlocking(int script, Process parent) {
        Process proc = startChild(script, parent);

        if (proc.getScript() == 0) return null;

        proc.setFlags(proc.getFlags() | FLAG_BLOCKS_PARENT);
        proc.getParent().setLockCount(proc.getParent().getLockCount() + 1);
        return proc;
    }

    public static void insertRoot(Process proc, int rootIndex) {
        Process root = roots[rootIndex];

        if (root != null) {
            root.setNext(proc);
            proc.setPrev(root);
        }

        proc.setRootIndex(rootIndex);
        roots[rootIndex] = proc;
    }

    public static void insertChild(Process proc, Process parent) {
        if (parent.getChild() != null) {
            parent.getChild().setNext(proc);
            proc.setPrev(parent.getChild());
        }

        parent.setChild(proc);
        proc.setParent(parent);
        proc.setRootIndex(-1);
    }

    public static void unlink(Process proc) {
        if (proc.getNext() != null) proc.getNext().setPrev(proc.getPrev());
        if (proc.getPrev() != null) proc.getPrev().setNext(proc.getNext());

        if (proc.getParent() != null) {
            if (proc.getParent().getChild() == proc) {
                proc.getParent().setChild(proc.getPrev());
            }
        } else if (roots[proc.getRootIndex()] == proc) roots[proc.getRootIndex()] = proc.getPrev();

        proc.setNext(null);
        proc.setPrev(null);
    }

    public static void endProc(Process proc) {
        if (proc == null) return;

        unlink(proc);
        deleteRecursive(proc);
    }

    public static void deleteRecursive(Process proc) {
        if (proc.getPrev() != null) deleteRecursive(proc.getPrev());
        if (proc.getChild() != null) deleteRecursive(proc.getChild());
        if ((proc.getFlags() & FLAG_ENDED) != 0) return;

        if (proc.getEndCallback() != null) proc.getEndCallback().run(proc, 0);

        free(proc);

        proc.setScript(0);
        proc.setIdleCallback(null);
        proc.setFlags(proc.getFlags() | FLAG_ENDED);

        if ((proc.getFlags() & FLAG_BLOCKS_PARENT) != 0)
            proc.getParent().setLockCount(proc.getParent().getLockCount() - 1);
    }

    public static void runScript(Process proc) {
        if (proc.getScript() == 0 || proc.getLockCount() > 0 || proc.getIdleCallback() != null) return;

        while (true) {
            int op = opcodeAt(proc.getCursor());
            OpHandler handler = handlers[op];

            if (handler == null) {
                if (warned.add(op)) {
                    Logger.error("Unimplemented Proc Op: " + op);
                }

                return;
            }

            if (!handler.execute(proc)) return;
            if (proc.getScript() == 0) return;
        }
    }

    public static void runRecursive(Process proc) {
        if (proc.getPrev() != null) runRecursive(proc.getPrev());

        if (proc.getLockCount() == 0 && (proc.getFlags() & FLAG_STARTING) == 0) {
            if (proc.getIdleCallback() == null) runScript(proc);
            if (proc.getIdleCallback() != null) proc.getIdleCallback().run(proc, 0);
            if ((proc.getFlags() & FLAG_ENDED) != 0) return;
        }

        if (proc.getChild() != null) runRecursive(proc.getChild());
    }

    public static void runTree(int rootIndex) {
        if (roots[rootIndex] != null) runRecursive(roots[rootIndex]);
    }

    public static void loadScript(int address, byte[] bytes) {
        scripts.put(address, bytes);
    }

    public static int opcodeAt(int address) {
        Map.Entry<Integer, byte[]> entry = scripts.floorEntry(address);
        return s16LE(entry.getValue(), address - entry.getKey());
    }

    public static int immAt(int address) {
        Map.Entry<Integer, byte[]> entry = scripts.floorEntry(address);
        return s16LE(entry.getValue(), address - entry.getKey() + 2);
    }

    public static int ptrAt(int address) {
        Map.Entry<Integer, byte[]> entry = scripts.floorEntry(address);
        return (int) u32LE(entry.getValue(), address - entry.getKey() + 4);
    }

    public static void addRoutine(int address, Routine routine) {
        routines.put(address & ~1, routine);
    }

    public static Routine routineAt(int address) {
        int key = address & ~1;
        Routine found = routines.get(key);

        if (found != null) return found;

        if (warned.add(key)) Logger.error("Missing Routine: 0x" + Integer.toHexString(key).toUpperCase());

        return missing;
    }

    private static void breakProc(Process proc) {
        proc.setIdleCallback(null);
    }

    private static Process find(int script) {
        for (int i = 0; i < PROC_COUNT; i++) {
            if (pool[i].getScript() == script) return pool[i];
        }

        return null;
    }

    private static void endEach(int script) {
        for (int i = 0; i < PROC_COUNT; i++) {
            if (pool[i].getScript() == script) endProc(pool[i]);
        }
    }

    private static void breakEach(int script) {
        for (int i = 0; i < PROC_COUNT; i++) {
            if (pool[i].getScript() == script) breakProc(pool[i]);
        }
    }

    private static void gotoLabel(Process proc, int label) {
        int at = proc.getScript();

        while (opcodeAt(at) != OP_END) {
            if (opcodeAt(at) == OP_LABEL && immAt(at) == label) {
                proc.setCursor(at);
                proc.setIdleCallback(null);
                return;
            }

            at += CMD_SIZE;
        }
    }

    private static void jumpTo(Process proc, int address) {
        proc.setCursor(address);
        proc.setIdleCallback(null);
    }

    private static void advance(Process proc) {
        proc.setCursor(proc.getCursor() + CMD_SIZE);
    }

    private static int updateSleep(Process proc, int arg) {
        proc.setSleepTime((proc.getSleepTime() - 1) & 0xFFFF);

        if (proc.getSleepTime() == 0) breakProc(proc);
        return 0;
    }

    private static void registerHandlers() {

        handlers[EndProc] = (proc) -> {
            endProc(proc);
            return false;
        };

        handlers[SetName] = (proc) -> {
            proc.setName(ptrAt(proc.getCursor()));
            advance(proc);
            return true;
        };

        handlers[Call] = (proc) -> {
            Routine routine = routineAt(ptrAt(proc.getCursor()));
            advance(proc);
            routine.run(proc, 0);
            return true;
        };

        handlers[Repeat] = (proc) -> {
            proc.setIdleCallback(routineAt(ptrAt(proc.getCursor())));
            advance(proc);
            return false;
        };

        handlers[SetEndCallback] = (proc) -> {
            proc.setEndCallback(routineAt(ptrAt(proc.getCursor())));
            advance(proc);
            return true;
        };

        handlers[StartChild] = (proc) -> {
            startChild(ptrAt(proc.getCursor()), proc);
            advance(proc);
            return true;
        };

        handlers[StartBlockingChild] = (proc) -> {
            startBlocking(ptrAt(proc.getCursor()), proc);
            advance(proc);
            return false;
        };

        handlers[WaitWhileExists] = (proc) -> {
            if (find(ptrAt(proc.getCursor())) != null) return false;
            advance(proc);
            return true;
        };

        handlers[EndEach] = (proc) -> {
            endEach(ptrAt(proc.getCursor()));
            advance(proc);
            return true;
        };

        handlers[BreakEach] = (proc) -> {
            breakEach(ptrAt(proc.getCursor()));
            advance(proc);
            return true;
        };

        handlers[GotoLabel] = (proc) -> {
            gotoLabel(proc, immAt(proc.getCursor()));
            return true;
        };

        handlers[Jump] = (proc) -> {
            jumpTo(proc, ptrAt(proc.getCursor()));
            return true;
        };

        handlers[Sleep] = (proc) -> {
            int time = immAt(proc.getCursor());

            if (time != 0) {
                proc.setSleepTime(time & 0xFFFF);
                proc.setIdleCallback(ScriptVM::updateSleep);
            }

            advance(proc);
            return false;
        };

        handlers[SetMark] = (proc) -> {
            proc.setMark(immAt(proc.getCursor()) & 0xFF);
            advance(proc);
            return true;
        };

        handlers[Block] = _ -> false;

        handlers[EndSelfIfDuplicate] = (proc) -> {
            int count = 0;

            for (int i = 0; i < PROC_COUNT; i++) {
                if (pool[i].getScript() == proc.getScript()) count += 1;
            }

            if (count > 1) {
                endProc(proc);
                return false;
            }

            advance(proc);
            return true;
        };

        handlers[SetUnreadFlag] = proc -> {
            proc.setFlags(proc.getFlags() | FLAG_UNREAD);
            advance(proc);
            return true;
        };

        handlers[RepeatWhileTrue] = proc -> {
            Routine routine = routineAt(ptrAt(proc.getCursor()));
            advance(proc);

            if (routine.run(proc, 0) == 1) {
                proc.setCursor(proc.getCursor() - CMD_SIZE);
                return false;
            }

            return true;
        };

        handlers[CallAndContinueIfTrue] = proc -> {
            Routine routine = routineAt(ptrAt(proc.getCursor()));
            advance(proc);
            return routine.run(proc, 0) != 0;
        };

        handlers[EndOtherDuplicate] = proc -> {
            for (int i = 0; i < PROC_COUNT; i++) {
                if (pool[i] != proc && pool[i].getScript() == proc.getScript()) {
                    endProc(pool[i]);
                    break;
                }
            }

            advance(proc);
            return true;
        };

        handlers[CallWithArgument] = proc -> {
            int arg = immAt(proc.getCursor());
            Routine routine = routineAt(ptrAt(proc.getCursor()));
            advance(proc);
            return routine.run(proc, arg) != 0;
        };

        OpHandler skip = proc -> {
            advance(proc);
            return true;
        };

        handlers[0x0B] = skip;
        handlers[0x13] = skip;
        handlers[0x15] = skip;
        handlers[0x19] = skip;

    }

}