package br.com.espacovista.model;

/** @param shelfLifeDays prazo em dias; nulo quando o prazo ainda não foi cadastrado */
public record Product(long id, LabelModule module, String name, Integer shelfLifeDays) { }
