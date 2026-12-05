package com.spabila.domain.site.command;

/** @param name nombre de la compañía; vacío o nulo lo quita */
public record UpdateSiteNameCommand(String name) {
}
