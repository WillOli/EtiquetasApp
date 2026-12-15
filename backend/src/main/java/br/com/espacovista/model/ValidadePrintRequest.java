package br.com.espacovista.model;

import br.com.espacovista.model.PrintRequest.LabelType;

public class ValidadePrintRequest {

    private String productName;
    private String dataFabricacao;
    private String dataAbertura;
    private String dataValidade;
    private int quantity;
    private LabelType labelType;
    private LabelStyle style = new LabelStyle();

    public ValidadePrintRequest() {
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getDataFabricacao() {
        return dataFabricacao;
    }

    public void setDataFabricacao(String dataFabricacao) {
        this.dataFabricacao = dataFabricacao;
    }

    public String getDataAbertura() {
        return dataAbertura;
    }

    public void setDataAbertura(String dataAbertura) {
        this.dataAbertura = dataAbertura;
    }

    public String getDataValidade() {
        return dataValidade;
    }

    public void setDataValidade(String dataValidade) {
        this.dataValidade = dataValidade;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public LabelType getLabelType() {
        return labelType;
    }

    public void setLabelType(LabelType labelType) {
        this.labelType = labelType;
    }

    public LabelStyle getStyle() { return style; }
    public void setStyle(LabelStyle style) { this.style = style; }
}
