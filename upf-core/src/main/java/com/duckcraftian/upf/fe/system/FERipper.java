package com.duckcraftian.upf.fe.system;

import com.duckcraftian.upf.fe.FEText;
import com.duckcraftian.upf.gba.cart.CartFileSystem;
import com.duckcraftian.upf.impl.IDisposable;
import com.duckcraftian.upf.serialization.UPDHSerializer;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.LinkedHashMap;
import java.util.Map;

import static com.duckcraftian.upf.fe.FireEmblem.ROM_SHA1;
import static com.duckcraftian.upf.fe.FireEmblem.TEXT_MSG_COUNT;

public class FERipper implements IDisposable {

    private final CartFileSystem cfs;

    public FERipper() throws IOException, URISyntaxException {
        cfs = new CartFileSystem("fe8");
    }

    public void rip(Path outFile) throws NoSuchAlgorithmException, IOException {
        MessageDigest digest = MessageDigest.getInstance("SHA-1");
        String actual = cfs.hash(digest);
        if (!actual.equals(ROM_SHA1))
            throw new RuntimeException("Wrong ROM, SHA1 Hash was: " + actual + ", needs to be: " + ROM_SHA1);

        LinkedHashMap<String, byte[]> entries = new LinkedHashMap<>();
        byte[] rom = cfs.read(0, (int) cfs.getTotalLength());

        entries.put("text/messages", ripText(rom));

        UPDHSerializer.write(outFile, entries);
    }

    private byte[] ripText(byte[] rom) throws IOException {
        FEText text = new FEText(rom);
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        for (int id = 0; id < TEXT_MSG_COUNT; id++) {
            byte[] message = text.decodeMessage(id);
            out.write(message);
        }

        out.close();
        return out.toByteArray();
    }

    @Override
    public void onDispose() {
        cfs.onDispose();
    }
}