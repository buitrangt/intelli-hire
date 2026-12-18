-- Topics are flat: no parent/child. The column stays (no destructive schema change), every row becomes a root.
UPDATE topics SET parent_id = NULL;
