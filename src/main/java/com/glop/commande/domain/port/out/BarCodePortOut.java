package com.glop.commande.domain.port.out;

import com.google.zxing.WriterException;


public interface BarCodePortOut {
    byte[] generateBarCode(String content) throws  WriterException;
}
