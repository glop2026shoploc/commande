package com.glop.commande.out.qrcodezxing;

import com.glop.commande.domain.port.out.BarCodePortOut;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;

import com.google.zxing.qrcode.QRCodeWriter;
import org.springframework.stereotype.Component;


import java.io.ByteArrayOutputStream;
import java.io.IOException;
@Component
public class BarCodeAdapterOut implements BarCodePortOut {
    @Override
    public byte[] generateBarCode(String content) throws  WriterException {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            QRCodeWriter barcodeWriter = new QRCodeWriter();
            BitMatrix bitMatrix =
                    barcodeWriter.encode(content, BarcodeFormat.QR_CODE, 200, 200);

             MatrixToImageWriter.writeToStream(bitMatrix,"PNG",out);
             return out.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}

