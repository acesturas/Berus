package rmicommonjars.rmi.common;

import java.rmi.Remote;
import java.rmi.RemoteException;

public interface PlayVideoService extends Remote {

	//used on rmi, daapt yung RMIServer and Client or yung Servlet na pinupuntahan ni client meron nitong jar na to para gumana
	boolean play(String requestCommand) throws RemoteException;
	
	boolean stop(String requestCommand) throws RemoteException;

}	