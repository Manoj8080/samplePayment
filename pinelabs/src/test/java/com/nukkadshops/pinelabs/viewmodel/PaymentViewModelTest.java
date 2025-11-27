package com.nukkadshops.pinelabs.viewmodel;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;

import com.nukkadshops.pinelabs.data.models.*;
import com.nukkadshops.pinelabs.data.repository.PaymentRepository;
import com.nukkadshops.pinelabs.sdk.PaymentConfig;
import com.nukkadshops.pinelabs.sdk.PaymentState;
import com.nukkadshops.pinelabs.viewmodels.PaymentViewModel;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import android.os.Handler;

import java.lang.reflect.Field;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import static org.mockito.Mockito.*;
import static org.junit.Assert.*;

public class PaymentViewModelTest {

    @Rule
    public InstantTaskExecutorRule rule = new InstantTaskExecutorRule();

    private PaymentViewModel vm;
    private PaymentRepository mockRepo;
    private Handler mockHandler;

    // Retrofit Call mocks
    private Call<UploadResponse> uploadCall;
    private Call<StatusResponse> statusCall;
    private Call<CancelResponse> cancelCall;

    @Before
    public void setup() throws Exception {

        // ----------------------------------------------------
        // 1. REAL PaymentConfig (NO MOCKING!)
        // ----------------------------------------------------
        PaymentConfig cfg = new PaymentConfig(
                "https://7f0901046751.ngrok-free.app/",
                29610,                            // merchantId
                1013483,                          // clientId
                "1221258",                        // storeId
                "a4c9741b-2889-47b8-be2f-ba42081a246e",  // security token
                "tony",                           // userId
                5                                 // timeout
        );

        // ----------------------------------------------------
        // 2. Mock Handler to avoid Looper / Android errors
        // ----------------------------------------------------
        mockHandler = mock(Handler.class);

        // ----------------------------------------------------
        // 3. Create ViewModel using test constructor
        // ----------------------------------------------------
        vm = new PaymentViewModel(cfg, mockHandler);

        // ----------------------------------------------------
        // 4. Inject MOCKED PaymentRepository
        // ----------------------------------------------------
        mockRepo = mock(PaymentRepository.class);

        Field repoField = PaymentViewModel.class.getDeclaredField("repo");
        repoField.setAccessible(true);
        repoField.set(vm, mockRepo);

        // ----------------------------------------------------
        // 5. Prepare Retrofit call mocks
        // ----------------------------------------------------
        uploadCall = mock(Call.class);
        statusCall = mock(Call.class);
        cancelCall = mock(Call.class);
    }

    // ------------------------------------------------------------
    // UPLOAD SUCCESS
    // ------------------------------------------------------------
    @Test
    public void test_upload_success() {

        UploadRequest req = new UploadRequest(
                "TN1", 1, "CARD", "100.00",
                "user1", 29610, "a4c9741b",
                "1221258", 1013483, 15
        );

        UploadResponse mockResp = new UploadResponse();
        mockResp.ptr = 555L;

        doAnswer(inv -> {
            Callback<UploadResponse> cb = inv.getArgument(1);
            cb.onResponse(uploadCall, Response.success(mockResp));
            return null;
        }).when(mockRepo).upload(eq(req), any());

        vm.uploadPayment(req);

        assertEquals(PaymentState.UPLOAD_DONE, vm.state.getValue());
        assertEquals(mockResp, vm.uploadResponse.getValue());
        assertEquals(555L, (long) vm.ptr.getValue());

        // polling must start
        verify(mockHandler).post(any(Runnable.class));
    }

    // ------------------------------------------------------------
    // UPLOAD FAILURE
    // ------------------------------------------------------------
    @Test
    public void test_upload_failure() {

        UploadRequest req = new UploadRequest(
                "TN1", 1, "CARD", "100.00",
                "user1", 29610, "a4c9741b",
                "1221258", 1013483, 15
        );

        doAnswer(inv -> {
            Callback<UploadResponse> cb = inv.getArgument(1);
            cb.onFailure(uploadCall, new Throwable("Network error"));
            return null;
        }).when(mockRepo).upload(eq(req), any());

        vm.uploadPayment(req);

        assertEquals(PaymentState.ERROR, vm.state.getValue());
    }

    // ------------------------------------------------------------
    // STATUS SUCCESS
    // ------------------------------------------------------------
    @Test
    public void test_status_success() {

        // First: start polling manually (what uploadPayment normally does)
        vm.startStatusPolling(12345L);

        StatusRequest req = new StatusRequest(
                101, "token", "store1", 99, 12345L
        );

        StatusResponse mockResp = new StatusResponse();
        mockResp.rm = "Approved";

        doAnswer(inv -> {
            Callback<StatusResponse> cb = inv.getArgument(1);
            cb.onResponse(statusCall, Response.success(mockResp));
            return null;
        }).when(mockRepo).status(eq(req), any());

        vm.checkStatus(req);

        assertEquals(PaymentState.CHECK_DONE, vm.state.getValue());
        assertEquals(mockResp, vm.statusResponse.getValue());

        // verify stopStatusPolling() was called
        verify(mockHandler).removeCallbacks(any(Runnable.class));
    }

    // ------------------------------------------------------------
    // STATUS FAILURE
    // ------------------------------------------------------------
    @Test
    public void test_status_failure() {

        StatusRequest req = new StatusRequest(
                29610, "a4c9741b", "1221258", 1013483, 12345L
        );

        doAnswer(inv -> {
            Callback<StatusResponse> cb = inv.getArgument(1);
            cb.onFailure(statusCall, new Throwable("Fail"));
            return null;
        }).when(mockRepo).status(eq(req), any());

        vm.checkStatus(req);

        assertEquals(PaymentState.ERROR, vm.state.getValue());
    }

    // ------------------------------------------------------------
    // CANCEL SUCCESS
    // ------------------------------------------------------------
    @Test
    public void test_cancel_success() {

        CancelRequest req = new CancelRequest(
                "1221258", 1013483, 29610,
                "a4c9741b", 555L, "100.00", true
        );

        CancelResponse mockResp = new CancelResponse();

        doAnswer(inv -> {
            Callback<CancelResponse> cb = inv.getArgument(1);
            cb.onResponse(cancelCall, Response.success(mockResp));
            return null;
        }).when(mockRepo).cancel(eq(req), any());

        vm.cancelPayment(req);

        assertEquals(PaymentState.CANCEL_DONE, vm.state.getValue());
        assertEquals(mockResp, vm.cancelResponse.getValue());
    }

    // ------------------------------------------------------------
    // CANCEL FAILURE
    // ------------------------------------------------------------
    @Test
    public void test_cancel_failure() {

        CancelRequest req = new CancelRequest(
                "1221258", 1013483, 29610,
                "a4c9741b", 555L, "100.00", true
        );

        doAnswer(inv -> {
            Callback<CancelResponse> cb = inv.getArgument(1);
            cb.onFailure(cancelCall, new Throwable("Fail"));
            return null;
        }).when(mockRepo).cancel(eq(req), any());

        vm.cancelPayment(req);

        assertEquals(PaymentState.ERROR, vm.state.getValue());
    }
}
