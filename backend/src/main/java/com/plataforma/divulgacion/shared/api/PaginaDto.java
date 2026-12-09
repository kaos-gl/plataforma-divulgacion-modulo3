package com.plataforma.divulgacion.shared.api;

import java.util.List;

public record PaginaDto<T>(List<T> items, int page, int size, long total) {}
