package model;

public class User {

    private int id;
    private String department;//部署
    private String name;//名前(担当者)
    private String pin;//パスワード
    
	public User(){}
	public User(String department,String name,String pin){
		
        this.department = department;
        this.name = name;
        this.pin = pin;                                     
	}
	public User(int id, String department,String name,String pin){
		this(department, name, pin);
		
		this.id=id;
	}
	public int getId() {
		return id;
	}
	public void setId(int id) {
		this.id = id;
	}
	public String getDepartment() {
		return department;
	}
	public void setDepartment(String department) {
		this.department = department;
	}
	public String getName() {
		return name;
	}
	public void setName(String name) {
		this.name = name;
	}
	public String getPin() {
		return pin;
	}
	public void setPin(String pin) {
		this.pin = pin;
	}


}