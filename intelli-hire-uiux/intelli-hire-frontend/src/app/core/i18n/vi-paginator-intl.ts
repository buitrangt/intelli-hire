// src/app/core/i18n/vi-paginator-intl.ts
import { Injectable } from '@angular/core';
import { MatPaginatorIntl } from '@angular/material/paginator';

/** Vietnamese labels for every mat-paginator (the UI language is Vietnamese, see design-system.md §9). */
@Injectable()
export class ViPaginatorIntl extends MatPaginatorIntl {
  override itemsPerPageLabel = 'Số mục mỗi trang';
  override nextPageLabel = 'Trang sau';
  override previousPageLabel = 'Trang trước';
  override firstPageLabel = 'Trang đầu';
  override lastPageLabel = 'Trang cuối';

  override getRangeLabel = (page: number, pageSize: number, length: number): string => {
    if (length === 0 || pageSize === 0) return `0 trên ${length}`;
    const start = page * pageSize;
    const end = Math.min(start + pageSize, length);
    return `${start + 1} – ${end} trên ${length}`;
  };
}
