package com.team33.financetracker.transaction.dto;

import java.math.BigDecimal;

public class TransferEstimateDTO {

    private Double amount;
    private Double transferFee;
    private Double netTransfer;
    private double feePercentage;

    public TransferEstimateDTO() {}

    public TransferEstimateDTO(Double amount, Double transferFee, Double netTransfer, double feePercentage) {
        this.amount = amount;
        this.transferFee = transferFee;
        this.netTransfer = netTransfer;
        this.feePercentage = feePercentage;
    }

    public Double getAmount() { return amount; }
    public void setAmount(Double amount) { this.amount = amount; }

    public Double getTransferFee() { return transferFee; }
    public void setTransferFee(Double transferFee) { this.transferFee = transferFee; }

    public Double getNetTransfer() { return netTransfer; }
    public void setNetTransfer(Double netTransfer) { this.netTransfer = netTransfer; }

    public double getFeePercentage() { return feePercentage; }
    public void setFeePercentage(double feePercentage) { this.feePercentage = feePercentage; }
}
