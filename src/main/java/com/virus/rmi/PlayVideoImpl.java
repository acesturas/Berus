package com.virus.rmi;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;

import com.virus.main.VideoPlayer;

import rmicommonjars.rmi.common.PlayVideoService;





public class PlayVideoImpl extends UnicastRemoteObject implements PlayVideoService {

    private static final long serialVersionUID = 1L;

    protected PlayVideoImpl() throws RemoteException {
        super();
    }
    private final VideoPlayer v = new VideoPlayer();
    
    @Override
    public boolean play(String requestCommand) throws RemoteException {

        System.out.println("\n========== RMI CALL START ==========");
        System.out.println("Thread: " + Thread.currentThread().getName());
        System.out.println("Request Command = " + requestCommand);

        try {            

            if ("PlayBerus".equals(requestCommand)) {

                v.start();
                return true;

            }

        } catch (Exception e) {
            System.err.println("PreviewServiceImpl error");
            e.printStackTrace();
            return false;

        } finally {
            System.out.println("========== RMI CALL END ==========\n");
        }

        return false;
    }

    @Override
    public boolean stop(String requestCommand) throws RemoteException{

        System.out.println("\n========== RMI CALL START ==========");
        System.out.println("Thread: " + Thread.currentThread().getName());
        System.out.println("Request Command = " + requestCommand);

        try {
        	
            if ("stop".equals(requestCommand)) {
                v.shutdown();
                return true;
            }

        } catch (Exception e) {
            System.err.println("PreviewServiceImpl error");
            e.printStackTrace();
            return false;

        } finally {
            System.out.println("========== RMI CALL END ==========\n");
        }

        return false;
    }
}