package com.team33.financetracker.transaction.dto;

public class TransferEstimateDTO {

    private Double amount;
    private Double transferFee;
    private Double netTransfer;
    private Double feePercentage;

    public TransferEstimateDTO() {}

    public TransferEstimateDTO(Double amount, Double transferFee, Double netTransfer, Double feePercentage) {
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

    public Double getFeePercentage() { return feePercentage; }
    public void setFeePercentage(Double feePercentage) { this.feePercentage = feePercentage; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private Double amount;
        private Double transferFee;
        private Double netTransfer;
        private Double feePercentage;

        public Builder amount(Double amount) { this.amount = amount; return this; }
        public Builder transferFee(Double transferFee) { this.transferFee = transferFee; return this; }
        public Builder netTransfer(Double netTransfer) { this.netTransfer = netTransfer; return this; }
        public Builder feePercentage(Double feePercentage) { this.feePercentage = feePercentage; return this; }

        public TransferEstimateDTO build() {
            return new TransferEstimateDTO(amount, transferFee, netTransfer, feePercentage);
        }
    }
}
