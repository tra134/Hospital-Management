package com.Hospital.api.common.persistence;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.*;

class SearchColumnBackfillTest {

    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final SearchColumnBackfill backfill = new SearchColumnBackfill(jdbc);

    @Test
    @SuppressWarnings("unchecked")
    void fillsNullRowsInBatchesUntilNoneLeft() {
        UUID id = UUID.randomUUID();
        when(jdbc.queryForList(contains("FROM patient WHERE")))
                .thenReturn(List.of(Map.of("id", id, "full_name", "Nguyễn Đức")))
                .thenReturn(List.of());
        when(jdbc.queryForList(contains("FROM patient_profile"))).thenReturn(List.of());
        when(jdbc.queryForList(contains("FROM staff"))).thenReturn(List.of());

        backfill.run(null);

        ArgumentCaptor<List<Object[]>> args = ArgumentCaptor.forClass(List.class);
        verify(jdbc, times(1)).batchUpdate(startsWith("UPDATE patient SET full_name_search"), args.capture());
        assertEquals("nguyen duc", args.getValue().get(0)[0]);
        assertEquals(id, args.getValue().get(0)[1]);
        verify(jdbc, times(2)).queryForList(contains("FROM patient WHERE"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void secondRunWithNothingToFillWritesNothing() {
        when(jdbc.queryForList(anyString())).thenReturn(List.of());

        backfill.run(null);

        verify(jdbc, never()).batchUpdate(anyString(), anyList());
        verify(jdbc, times(3)).queryForList(contains("full_name_search IS NULL"));
    }
}
