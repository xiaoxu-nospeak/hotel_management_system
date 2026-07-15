package com.hotel.management.service;

import com.hotel.management.dto.CleaningTaskRequest;
import com.hotel.management.dto.PageResult;
import com.hotel.management.entity.CleaningTask;
import com.hotel.management.entity.Room;
import com.hotel.management.enums.CleaningTaskStatus;
import com.hotel.management.enums.CleaningTaskType;
import com.hotel.management.enums.RoomStatus;
import com.hotel.management.repository.CleaningTaskRepository;
import com.hotel.management.repository.RoomRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CleaningTaskService {

    private final CleaningTaskRepository cleaningTaskRepository;
    private final RoomRepository roomRepository;

    public PageResult<CleaningTask> findPage(int page, int size, String status, LocalDate date) {
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "scheduledDate"));
        List<CleaningTask> all = cleaningTaskRepository.findAll();
        var filtered = all.stream()
                .filter(t -> status == null || status.isBlank() || t.getStatus().name().equals(status))
                .filter(t -> date == null || t.getScheduledDate().equals(date))
                .toList();

        int start = Math.min(page * size, filtered.size());
        int end = Math.min(start + size, filtered.size());
        List<CleaningTask> content = filtered.subList(start, end);

        PageResult<CleaningTask> result = new PageResult<>();
        result.setContent(content);
        result.setPage(page);
        result.setSize(size);
        result.setTotalElements(filtered.size());
        result.setTotalPages((int) Math.ceil((double) filtered.size() / size));
        result.setFirst(page == 0);
        result.setLast(end >= filtered.size());
        return result;
    }

    public CleaningTask findById(Long id) {
        return cleaningTaskRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("清洁任务不存在: " + id));
    }

    @Transactional
    public CleaningTask create(CleaningTaskRequest request) {
        Room room = roomRepository.findById(request.getRoomId())
                .orElseThrow(() -> new EntityNotFoundException("房间不存在: " + request.getRoomId()));

        CleaningTask task = new CleaningTask();
        task.setRoom(room);
        task.setAssignedTo(request.getAssignedTo());
        task.setPriority(request.getPriority() != null ? request.getPriority() : 0);
        task.setScheduledDate(request.getScheduledDate() != null ? request.getScheduledDate() : LocalDate.now());
        task.setRemark(request.getRemark());
        task.setStatus(CleaningTaskStatus.PENDING);

        if (request.getTaskType() != null && !request.getTaskType().isBlank()) {
            task.setTaskType(CleaningTaskType.valueOf(request.getTaskType()));
        }

        // 创建清洁任务时，如果房间是 AVAILABLE，改为 CLEANING
        if (room.getStatus() == RoomStatus.AVAILABLE) {
            room.setStatus(RoomStatus.CLEANING);
            roomRepository.save(room);
        }

        return cleaningTaskRepository.save(task);
    }

    @Transactional
    public CleaningTask update(Long id, CleaningTaskRequest request) {
        CleaningTask task = findById(id);
        if (request.getAssignedTo() != null) task.setAssignedTo(request.getAssignedTo());
        if (request.getPriority() != null) task.setPriority(request.getPriority());
        if (request.getScheduledDate() != null) task.setScheduledDate(request.getScheduledDate());
        if (request.getRemark() != null) task.setRemark(request.getRemark());
        if (request.getTaskType() != null && !request.getTaskType().isBlank()) {
            task.setTaskType(CleaningTaskType.valueOf(request.getTaskType()));
        }
        return cleaningTaskRepository.save(task);
    }

    @Transactional
    public CleaningTask start(Long id) {
        CleaningTask task = findById(id);
        if (task.getStatus() != CleaningTaskStatus.PENDING) {
            throw new IllegalStateException("只有待处理的任务可以开始，当前状态: " + task.getStatus());
        }
        task.setStatus(CleaningTaskStatus.IN_PROGRESS);
        task.setStartedAt(LocalDateTime.now());
        return cleaningTaskRepository.save(task);
    }

    @Transactional
    public CleaningTask complete(Long id) {
        CleaningTask task = findById(id);
        if (task.getStatus() != CleaningTaskStatus.IN_PROGRESS) {
            throw new IllegalStateException("只有进行中的任务可以完成，当前状态: " + task.getStatus());
        }
        task.setStatus(CleaningTaskStatus.COMPLETED);
        task.setCompletedAt(LocalDateTime.now());

        // 完成清洁后，房间变为 AVAILABLE
        Room room = task.getRoom();
        if (room.getStatus() == RoomStatus.CLEANING) {
            room.setStatus(RoomStatus.AVAILABLE);
            roomRepository.save(room);
        }

        return cleaningTaskRepository.save(task);
    }

    @Transactional
    public void delete(Long id) {
        cleaningTaskRepository.deleteById(id);
    }

    public List<CleaningTask> findByDate(LocalDate date) {
        return cleaningTaskRepository.findByScheduledDate(date);
    }

    public Map<String, Object> getTodayOverview() {
        LocalDate today = LocalDate.now();
        Map<String, Object> overview = new LinkedHashMap<>();
        overview.put("statusCounts", cleaningTaskRepository.countByStatusOnDate(today));
        overview.put("assigneeCounts", cleaningTaskRepository.countByAssigneeOnDate(today));
        overview.put("completedCount", cleaningTaskRepository.countCompletedOnDate(today));
        overview.put("totalCount", cleaningTaskRepository.countTotalOnDate(today));
        return overview;
    }
}
