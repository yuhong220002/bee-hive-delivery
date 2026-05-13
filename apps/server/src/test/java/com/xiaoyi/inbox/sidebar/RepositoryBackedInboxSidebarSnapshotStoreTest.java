package com.xiaoyi.inbox.sidebar;

import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class RepositoryBackedInboxSidebarSnapshotStoreTest {
    private InboxSidebarSnapshotRepository snapshotRepository;
    private RepositoryBackedInboxSidebarSnapshotStore snapshotStore;

    @BeforeEach
    void setUp() {
        snapshotRepository = Mockito.mock(InboxSidebarSnapshotRepository.class);
        snapshotStore = new RepositoryBackedInboxSidebarSnapshotStore(snapshotRepository);
    }

    @Test
    void saveShouldReloadExistingSnapshotWhenColdStartInsertHitsUniqueConstraint() {
        InboxSidebarSnapshot newSnapshot = new InboxSidebarSnapshot();
        newSnapshot.setTenantId("tenant-1");
        newSnapshot.setConversationKey("conv-1");
        newSnapshot.setCustomerKey("customer-1");

        InboxSidebarSnapshot persistedSnapshot = new InboxSidebarSnapshot();
        persistedSnapshot.setId("snapshot-1");
        persistedSnapshot.setTenantId("tenant-1");
        persistedSnapshot.setConversationKey("conv-1");
        persistedSnapshot.setCustomerKey("customer-1");

        Mockito.doThrow(new RuntimeException(
            "insert failed",
            new ConstraintViolationException("uniq_inbox_sidebar_snapshot_tenant_conversation", Set.of())
        )).when(snapshotRepository).save(newSnapshot);
        Mockito.when(snapshotRepository.findByConversationKeyAndTenantId("conv-1", "tenant-1"))
            .thenReturn(Optional.of(persistedSnapshot));

        InboxSidebarSnapshot result = snapshotStore.save(newSnapshot);

        assertSame(persistedSnapshot, result);
        assertEquals("snapshot-1", result.getId());
        Mockito.verify(snapshotRepository).save(newSnapshot);
        Mockito.verify(snapshotRepository).findByConversationKeyAndTenantId("conv-1", "tenant-1");
        Mockito.verify(snapshotRepository, Mockito.never()).update(Mockito.any());
    }
}
