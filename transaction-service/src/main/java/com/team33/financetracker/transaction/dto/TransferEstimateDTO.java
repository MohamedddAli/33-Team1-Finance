package com.team33.financetracker.transaction.dto;

import java.math.BigDecimal;

public class TransferEstimateDTO {

    private BigDecimal amount;
    private BigDecimal transferFee;
    private BigDecimal netTransfer;
    private double feePercentage;

    public TransferEstimateDTO() {}

    public TransferEstimateDTO(BigDecimal amount, BigDecimal transferFee, BigDecimal netTransfer, double feePercentage) {
        this.amount = amount;
        this.transferFee = transferFee;
        this.netTransfer = netTransfer;
        this.feePercentage = feePercentage;
    }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public BigDecimal getTransferFee() { return transferFee; }
    public void setTransferFee(BigDecimal transferFee) { this.transferFee = transferFee; }

    public BigDecimal getNetTransfer() { return netTransfer; }
    public void setNetTransfer(BigDecimal netTransfer) { this.netTransfer = netTransfer; }

    public double getFeePercentage() { return feePercentage; }
    public void setFeePercentage(double feePercentage) { this.feePercentage = feePercentage; }
}
